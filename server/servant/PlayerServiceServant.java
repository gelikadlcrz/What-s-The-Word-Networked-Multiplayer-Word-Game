package servant;

import common.exceptions.AuthenticationFailedException;
import common.exceptions.GameLobbyTimeoutException;
import common.exceptions.IsLoggedInException;
import common.model.game.GameModel;
import common.model.game.GameRound;
import common.model.game.GameStatus;
import common.model.player.PlayerModel;
import common.services.game.GameCallback;
import common.services.player.PlayerServicePOA;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class PlayerServiceServant extends PlayerServicePOA {

    // Instance variables for managing player and game sessions
    private final Map<String, PlayerModel> registeredPlayersByUsername; // Key = username, value = Player
    private final Map<Integer, PlayerModel> registeredPlayersByID;
    private final Map<Integer, Boolean> loggedInPlayers;
    private final Map<Integer, GameCallback> playerCallbacks;
    private final AtomicInteger player_idCounter;

    // Instance variables for lobbies and active games (WAITING or IN_PROGRESS)
    private final Map<Integer, GameModel> games;
    private final Map<Integer, Integer> playerToGameMap;
    private final AtomicInteger game_idCounter;
    private long gameLobbyWaitingTime; // 10s default
    private long gameRoundDuration; // 30s default

    private final ScheduledExecutorService gameTimersScheduler;

    public PlayerServiceServant() {
        registeredPlayersByUsername = new ConcurrentHashMap<>();
        registeredPlayersByID = new ConcurrentHashMap<>();
        loggedInPlayers = new ConcurrentHashMap<>();
        playerCallbacks = new ConcurrentHashMap<>();
        player_idCounter = new AtomicInteger(1);

        games = new ConcurrentHashMap<>();
        playerToGameMap = new ConcurrentHashMap<>();
        game_idCounter = new AtomicInteger(1);
        gameLobbyWaitingTime = 10;
        gameRoundDuration = 30;

        gameTimersScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "GameTimerScheduler");
            t.setDaemon(true);
            return t;
        });

        // test only, player must be read from mysql database
        testPlayer("1", "1");
        testPlayer("2", "2");
    }

    @Override
    public PlayerModel login(String username, String password, GameCallback callback) throws AuthenticationFailedException, IsLoggedInException {
        try {
            if (username == null || password == null) {
                System.out.println("Username or password cannot be empty.");
                throw new AuthenticationFailedException("Username/password cannot be null");
            }

            String usernameInput = username.trim();
            PlayerModel storedPlayer = registeredPlayersByUsername.get(usernameInput);

            if (storedPlayer == null) {
                System.out.println("Login failed - user not found: " + usernameInput);
                throw new AuthenticationFailedException("User not found: " + usernameInput);
            }

            if (!storedPlayer.password.equals(password)) {
                System.out.println("Login failed - wrong password for: " + usernameInput);
                throw new AuthenticationFailedException("Invalid password for: " + usernameInput);
            }

            if (loggedInPlayers.getOrDefault(storedPlayer.player_id, false)) {
                System.out.println("Login failed. User - " + usernameInput + " is currently logged in.");
                throw new IsLoggedInException("User " + usernameInput + " is currently logged in.");
            }

            PlayerModel returnPlayer = new PlayerModel(
                    storedPlayer.player_id,
                    storedPlayer.username,
                    "",
                    storedPlayer.totalWinCount
            );

            loggedInPlayers.put(storedPlayer.player_id, true);

            System.out.println("\n[LOGIN] Player " + username + " has logged in.");

            if (callback != null) {
                playerCallbacks.put(storedPlayer.player_id, callback);
                System.out.println("[LOGIN] Callback for Player " + storedPlayer.player_id + " has been registered.");
            }

            return returnPlayer;

        } catch (AuthenticationFailedException | IsLoggedInException e) {
            throw e;
        } catch (Exception e) {
            System.err.println("Login error for username: " + username + ": " + e.getMessage());
            e.printStackTrace();
            throw new org.omg.CORBA.UNKNOWN("Login processing error" + e.getMessage());
        }
    }

    @Override
    public boolean logout(int player_id) {
        return false;
    }

    @Override
    public int joinOrCreateGame(int player_id) throws GameLobbyTimeoutException {
        System.out.println("\n[LOBBY] Player " + player_id + " attempting to join/create game.");

        if (!loggedInPlayers.getOrDefault(player_id, false)) {
            System.err.println("Player " + player_id + " is not logged in.");
            throw new org.omg.CORBA.NO_PERMISSION("Player " + player_id + " is not logged in.");
        }

        GameCallback playerCallback = playerCallbacks.get(player_id);

        if (playerCallback == null) {
            System.err.println("Player " + player_id + " has no callback assigned.");
            throw new org.omg.CORBA.INTERNAL("Callback not found for logged-in player " + player_id);
        }

        Integer existingGameID = playerToGameMap.get(player_id);

        if (existingGameID != null) {
            GameModel existingGame = games.get(existingGameID);

            if (existingGame != null) {
                if (existingGame.status == GameStatus.WAITING) {
                    System.out.println("Player " + player_id + " joined the following game lobby: " + existingGameID);
                    return existingGameID;
                } else if (existingGame.status == GameStatus.IN_PROGRESS) {
                    System.out.println("Player " + player_id + " already in active game: " + existingGameID);
                    throw new org.omg.CORBA.NO_PERMISSION("Player is already in an active game.");
                }
            }
        }

        PlayerModel playerDetails = registeredPlayersByID.get(player_id);

         if (playerDetails == null) {
            System.err.println("Player " + player_id + " details not found.");
             throw new org.omg.CORBA.INTERNAL("Player details not found for player " + player_id);
        }

        synchronized (games) {
            for (GameModel waitingGame : games.values()) {
                if (waitingGame.status == GameStatus.WAITING && waitingGame.player_ids.length < 2) {
                    List<Integer> pIDs = new ArrayList<>(Arrays.stream(waitingGame.player_ids).boxed().collect(Collectors.toList()));

                    if (!pIDs.contains(player_id)) {
                        pIDs.add(player_id);
                    }

                    waitingGame.player_ids = pIDs.stream().mapToInt(i -> i).toArray(); // convert integer list to int array

                    playerToGameMap.put(player_id, waitingGame.game_id);

                    System.out.println("Player " + playerDetails.username + " joined game: " + waitingGame.game_id);

                    for (int pID_inGame : waitingGame.player_ids) {
                        if (pID_inGame != player_id) {
                            GameCallback otherPlayerCallback = playerCallbacks.get(pID_inGame);

                            if (otherPlayerCallback != null) {
                                try {
                                    otherPlayerCallback.onPlayerJoined(playerDetails);
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }
                        }
                    }

                    if (waitingGame.player_ids.length == 2) {
                        System.out.println("Game " + waitingGame.game_id + " already has 2 players. Starting game...");
                        startGameLogic(waitingGame);
                    }

                    return waitingGame.game_id;
                }
            }

            System.out.println("[LOBBY] No active game lobby found. Creating new game lobby for: " + playerDetails.username);

            final int newGameID = game_idCounter.getAndIncrement();
            GameModel newGame = new GameModel();
            newGame.game_id = newGameID;
            newGame.player_ids = new int[]{player_id};
            newGame.status = GameStatus.WAITING;
            newGame.waitingDuration = (int) this.gameLobbyWaitingTime;
            newGame.gameRoundDuration = (int) this.gameRoundDuration;
            newGame.currentRoundNumber = 0;
            newGame.roundsPlayed = new GameRound[0];
            newGame.gameWinner_id = -1;

            games.put(newGameID, newGame);
            playerToGameMap.put(player_id, newGameID);

            System.out.println("[LOBBY] Player " + playerDetails.username + " successfully created game lobby with Game ID: " + newGameID);

            final int initiatingPlayerID = player_id;

            gameTimersScheduler.schedule(() -> {
                synchronized (games) {
                    GameModel gameToCheck = games.get(newGameID);

                    if (gameToCheck != null && gameToCheck.status == GameStatus.WAITING && gameToCheck.player_ids.length < 2) {
                        boolean isPlayerAloneInLobby = false;

                        if (gameToCheck.player_ids.length == 1 && gameToCheck.player_ids[0] == initiatingPlayerID) {
                            isPlayerAloneInLobby = true;
                        }

                        if (isPlayerAloneInLobby) {
                            System.out.println("[LOBBY] Lobby (Game ID: " + newGameID + ") timed out for lobby creator " + initiatingPlayerID + ". Removing game.");
                        }

                        games.remove(newGameID);

                        for (int pID_inLobby : gameToCheck.player_ids) {
                            playerToGameMap.remove(pID_inLobby, newGameID);
                        }

                        GameCallback callback = playerCallbacks.get(initiatingPlayerID);
                        if (callback != null) {
                            try {
                                callback.onError("Lobby for game " + newGameID + " timed out.");
                            } catch (Exception e) {
                                System.err.println("[LOBBY] Error sending timeout notification to player " + initiatingPlayerID + ": " + e.getMessage());
                                e.printStackTrace();
                            }
                        } else if (gameToCheck != null && gameToCheck.status == GameStatus.WAITING && gameToCheck.player_ids.length >= 2) {
                            System.out.println("Lobby timer started...");
                            startGameLogic(gameToCheck);
                        }
                    }
                }
            }, this.gameLobbyWaitingTime, TimeUnit.SECONDS);

            System.out.println("[LOBBY] Game lobby timer started for Game ID: " + newGameID + " (" + this.gameLobbyWaitingTime + "s)");

            return newGameID;
        }
    }

    // Helper method for leaveGame() from GameService
    public void leaveGameInternal(int game_id, int player_id) throws Exception {
        System.out.println("[LEAVE GAME] Player " + player_id + " attempting to leave game: " + game_id);

        if (!loggedInPlayers.getOrDefault(player_id, false)) {
            System.err.println("Player " + player_id + " is not logged in.");
            throw new org.omg.CORBA.NO_PERMISSION("Player " + player_id + " is not logged in.");
        }

        GameModel game = games.get(game_id);
        if (game == null) {
            System.err.println("Game " + game_id + " not found.");
            throw new Exception("Game " + game_id + " not found.");
        }

        Integer playerCurrentGame = playerToGameMap.get(player_id);
        if (playerCurrentGame == null || !playerCurrentGame.equals(game_id)) {
            System.err.println("Player " + player_id + " is not in game " + game_id);
            throw new org.omg.CORBA.NO_PERMISSION("Player " + player_id + " is not in game " + game_id);
        }

        PlayerModel playerDetails = registeredPlayersByID.get(player_id);
        if (playerDetails == null) {
            System.err.println("Player " + player_id + " details not found.");
            throw new org.omg.CORBA.INTERNAL("Player details not found for player " + player_id);
        }

        synchronized (games) {
            List<Integer> playerList = new ArrayList<>(Arrays.stream(game.player_ids).boxed().collect(Collectors.toList()));
            playerList.remove(Integer.valueOf(player_id));
            game.player_ids = playerList.stream().mapToInt(i -> i).toArray();

            playerToGameMap.remove(player_id);

            System.out.println("[LEAVE GAME] Player " + playerDetails.username + " has left the game.");

            if (game.status == GameStatus.WAITING) {
                if (game.player_ids.length == 0) {
                    System.out.println("[LEAVE GAME] Game lobby (Game ID = " + game_id + ") has no players left. Discarding game lobby...");
                    games.remove(game_id);
                } else {
                    for (int remainingPlayerId : game.player_ids) {
                        GameCallback callback = playerCallbacks.get(remainingPlayerId);
                        if (callback != null) {
                            try {
                                callback.onPlayerLeft(playerDetails);
                            } catch (Exception e) {
                                System.err.println("Error notifying player " + remainingPlayerId + " about player leaving: " + e.getMessage());
                                e.printStackTrace();
                            }
                        }
                    }
                }
            } else if (game.status == GameStatus.IN_PROGRESS) {
                if (game.player_ids.length == 0) {
                    System.out.println("Game " + game_id + " has no players left during gameplay. Ending game.");
                    game.status = GameStatus.COMPLETED;
                    games.remove(game_id);
                } else if (game.player_ids.length == 1) {
                    int winnerId = game.player_ids[0];
                    game.gameWinner_id = winnerId;
                    game.status = GameStatus.COMPLETED;

                    System.out.println("Player " + winnerId + " wins game " + game_id + " by default (opponent left)");

                    PlayerModel winnerPlayer = registeredPlayersByID.get(winnerId);

                    GameCallback winnerCallback = playerCallbacks.get(winnerId);
                    if (winnerCallback != null && winnerPlayer != null) {
                        try {
                            winnerCallback.onGameEnd(game, winnerPlayer);
                        } catch (Exception e) {
                            System.err.println("Error notifying winner: " + e.getMessage());
                            e.printStackTrace();
                        }
                    } else if (winnerPlayer == null) {
                        System.err.println("Winner player details not found for player " + winnerId);
                    }

                    playerToGameMap.remove(winnerId);
                    games.remove(game_id);
                } else {
                    for (int remainingPlayerId : game.player_ids) {
                        GameCallback callback = playerCallbacks.get(remainingPlayerId);
                        if (callback != null) {
                            try {
                                callback.onPlayerLeft(playerDetails);
                            } catch (Exception e) {
                                System.err.println("Error notifying player " + remainingPlayerId + " about player leaving: " + e.getMessage());
                                e.printStackTrace();
                            }
                        }
                    }
                }
            }
        }
    }

    // Helper method for joinOrCreateGame()
    private void startGameLogic(GameModel game) {
        System.out.println("Starting game: " + game.game_id);

        if (game.status != GameStatus.WAITING || game.player_ids.length < 2) {
            System.out.println("Game " + game.game_id + " unable to start.");
            return;
        }

        game.status = GameStatus.IN_PROGRESS;

        System.out.println("Game " + game.game_id + " is IN_PROGRESS. Notifying players: " + Arrays.stream(game.player_ids)
                .mapToObj(Integer::toString).collect(Collectors.joining(", ")));

        for (int player_id : game.player_ids) {
            GameCallback callback = playerCallbacks.get(player_id);

            if (callback != null) {
                try {
                    callback.onGameStart(game);
                } catch (Exception e) {
                    e.printStackTrace();
                    System.err.println("Error onGameStart() callback");
                }
            }
        }

        System.out.println("Game " + game.game_id + " started...");

        // TODO Continue implementation with game logic
    }

    @Override
    public PlayerModel[] getLeaderboard(int topN) {
        return new PlayerModel[0];
    }

    @Override
    public int getLobbyWaitTimeConfiguration() {
        System.out.println("[CONFIG]: Client requested lobby waiting time. Sending: " + this.gameLobbyWaitingTime + "s");
        return (int) this.gameLobbyWaitingTime;
    }

    @Override
    public int getGameDurationConfiguration() {
        return 0;
    }

    // TESTER
    private void testPlayer(String username, String password) {
        PlayerModel player = new PlayerModel();
        player.player_id = player_idCounter.getAndIncrement();
        player.username = username;
        player.password = password;
        player.totalWinCount = 0;

        registeredPlayersByUsername.put(username, player);
        registeredPlayersByID.put(player.player_id, player);
    }
}
