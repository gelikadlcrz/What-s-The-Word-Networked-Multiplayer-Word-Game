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
import java.util.concurrent.*;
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

    private static final int MAX_PLAYERS_PER_GAME = 5;

    private final ScheduledExecutorService lobbyTimeoutScheduler;
    private final Map<Integer, ScheduledFuture<?>> firstPlayerLobbyTimeoutTasks;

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

        lobbyTimeoutScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "GameTimerScheduler");
            t.setDaemon(true);
            return t;
        });

        firstPlayerLobbyTimeoutTasks = new ConcurrentHashMap<>();

        // test only, player must be read from mysql database
        testPlayer("1", "1");
        testPlayer("2", "2");
        testPlayer("3", "3");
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
    public int joinOrCreateGame(int joiningPlayerId) throws GameLobbyTimeoutException {
        System.out.println("\n[LOBBY SERVER] Player " + joiningPlayerId + " attempting to join/create game.");

        PlayerModel joiningPlayerDetails = validatePlayerForLobby(joiningPlayerId);
        GameCallback joiningPlayerCallback = playerCallbacks.get(joiningPlayerId);

        Integer existingGameId = playerToGameMap.get(joiningPlayerId);
        if (existingGameId != null) {
            int gameIdFromHandle = handlePlayerAlreadyInGame(joiningPlayerId, existingGameId, joiningPlayerCallback);
            if (gameIdFromHandle != -1) {
                return gameIdFromHandle;
            }
        }

        synchronized (games) {
            GameModel availableLobby = findAvailableLobby();
            if (availableLobby != null) {
                return joinExistingLobby(availableLobby, joiningPlayerDetails, joiningPlayerCallback);
            } else {
                return createNewLobby(joiningPlayerDetails);
            }
        }
    }

// ---------------------------------------------------------------------------
// --- Helper Methods for joinOrCreateGame ---
// ---------------------------------------------------------------------------

    private PlayerModel validatePlayerForLobby(int playerId) {
        if (!loggedInPlayers.getOrDefault(playerId, false)) {
            System.err.println("  Error: Player " + playerId + " is not logged in.");
            throw new org.omg.CORBA.NO_PERMISSION("Player " + playerId + " is not logged in.");
        }

        PlayerModel playerDetails = registeredPlayersByID.get(playerId);
        GameCallback playerCallback = playerCallbacks.get(playerId);

        if (playerDetails == null || playerCallback == null) {
            System.err.println("  Error: Player details or callback missing for player " + playerId);
            throw new org.omg.CORBA.INTERNAL("Player data incomplete for player " + playerId);
        }

        return playerDetails;
    }

    private int handlePlayerAlreadyInGame(int playerId, int existingGameId, GameCallback playerCallback) {
        GameModel currentAssignedGame = games.get(existingGameId);

        if (currentAssignedGame != null) {
            if (currentAssignedGame.status == GameStatus.IN_PROGRESS) {
                System.out.println("  Player " + playerId + " is already in an IN_PROGRESS game: " + existingGameId);
                throw new org.omg.CORBA.NO_PERMISSION("Player is already in an active game.");
            } else if (currentAssignedGame.status == GameStatus.WAITING) {
                System.out.println("  Player " + playerId + " is already in WAITING lobby: " + existingGameId + ". Re-sending lobby state.");

                for (int pIdInLobby : currentAssignedGame.player_ids) {
                    if (pIdInLobby != playerId) {
                        PlayerModel otherPlayer = registeredPlayersByID.get(pIdInLobby);
                        if (otherPlayer != null) {
                            try {
                                playerCallback.onPlayerJoined(otherPlayer);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }
                }

                return existingGameId;
            }
        }

        return -1;
    }

    private GameModel findAvailableLobby() {
        for (GameModel lobby : games.values()) {
            if (lobby.status == GameStatus.WAITING && lobby.player_ids.length < MAX_PLAYERS_PER_GAME) {
                return lobby;
            }
        }
        return null;
    }

    private int joinExistingLobby(GameModel lobbyToJoin, PlayerModel joiningPlayerDetails, GameCallback joiningPlayerCallback) {
        int joiningPlayerId = joiningPlayerDetails.player_id;
        System.out.println("  Player " + joiningPlayerDetails.username + " joining existing lobby ID: " + lobbyToJoin.game_id +
                " (current players: " + lobbyToJoin.player_ids.length + "/" + MAX_PLAYERS_PER_GAME + ")");

        if (lobbyToJoin.player_ids.length == 1) {
            cancelFirstPlayerTimeout(lobbyToJoin.game_id);
        }

        List<Integer> idsOfPlayersAlreadyInLobby = Arrays.stream(lobbyToJoin.player_ids).boxed().collect(Collectors.toList());

        List<Integer> allPlayerIdsNow = new ArrayList<>(idsOfPlayersAlreadyInLobby);
        allPlayerIdsNow.add(joiningPlayerId);

        lobbyToJoin.player_ids = allPlayerIdsNow.stream().mapToInt(Integer::intValue).toArray();
        playerToGameMap.put(joiningPlayerId, lobbyToJoin.game_id);

        notifyPlayersOfNewJoiner(idsOfPlayersAlreadyInLobby, joiningPlayerDetails);
        notifyNewJoinerOfExistingPlayers(joiningPlayerCallback, idsOfPlayersAlreadyInLobby);

        if (lobbyToJoin.player_ids.length >= MAX_PLAYERS_PER_GAME) {
            System.out.println("Lobby " + lobbyToJoin.game_id + " is now full with " + MAX_PLAYERS_PER_GAME + " players. Initiating game start...");
            initiateGameStart(lobbyToJoin);
        } else {
            System.out.println("Lobby " + lobbyToJoin.game_id + " now has " + lobbyToJoin.player_ids.length + " players.");
        }

        return lobbyToJoin.game_id;
    }

    private int createNewLobby(PlayerModel firstPlayerDetails) {
        int firstPlayerId = firstPlayerDetails.player_id;
        System.out.println("No active lobby found. Player " + firstPlayerDetails.username + " creating new lobby.");

        final int newGameId = game_idCounter.getAndIncrement();
        GameModel newGame = new GameModel();
        newGame.game_id = newGameId;
        newGame.player_ids = new int[]{firstPlayerId};
        newGame.status = GameStatus.WAITING;
        newGame.waitingDuration = (int) this.gameLobbyWaitingTime;
        newGame.gameRoundDuration = (int) this.gameRoundDuration;
        newGame.currentRoundNumber = 0;
        newGame.roundsPlayed = new GameRound[0];
        newGame.gameWinner_id = -1;

        games.put(newGameId, newGame);
        playerToGameMap.put(firstPlayerId, newGameId);
        System.out.println("  New lobby created with ID: " + newGameId);

        scheduleFirstPlayerTimeout(newGame, firstPlayerId);
        return newGameId;
    }

    private void notifyPlayersOfNewJoiner(List<Integer> existingPlayerIds, PlayerModel newJoinerDetails) {
        for (int existingPlayerId : existingPlayerIds) {
            GameCallback existingPlayerCallback = playerCallbacks.get(existingPlayerId);

            if (existingPlayerCallback != null) {
                try {
                    existingPlayerCallback.onPlayerJoined(newJoinerDetails);
                } catch (Exception e) {
                    System.err.println("Error notifying player " + existingPlayerId + " of new joiner: " + e.getMessage());
                }
            }
        }
    }

    private void notifyNewJoinerOfExistingPlayers(GameCallback newJoinerCallback, List<Integer> existingPlayerIds) {
        for (int existingPlayerId : existingPlayerIds) {
            PlayerModel existingPlayerDetails = registeredPlayersByID.get(existingPlayerId);

            if (existingPlayerDetails != null) {
                try {
                    newJoinerCallback.onPlayerJoined(existingPlayerDetails);
                } catch (Exception e) {
                    System.err.println("    Error notifying new joiner about existing player " + existingPlayerId + ": " + e.getMessage());
                }
            }
        }
    }

    private void scheduleFirstPlayerTimeout(GameModel game, int firstPlayerId) {
        final int gameId = game.game_id;
        cancelFirstPlayerTimeout(gameId);

        ScheduledFuture<?> timeoutTask = lobbyTimeoutScheduler.schedule(() -> {
            synchronized (games) {
                GameModel gameAtTimeout = games.get(gameId);

                if (gameAtTimeout != null && gameAtTimeout.status == GameStatus.WAITING && gameAtTimeout.player_ids.length < 2) {
                    System.out.println("[PLAYER TIMEOUT] Lobby " + gameId + " timed out (players: " + gameAtTimeout.player_ids.length + ").");

                    for (int pIdInLobby : gameAtTimeout.player_ids){
                        playerToGameMap.remove(pIdInLobby);
                        GameCallback callback = playerCallbacks.get(pIdInLobby);

                        if (callback != null) {
                            try {
                                callback.onError("Lobby for game " + gameId + " timed out. Not enough players joined.");
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }
                    games.remove(gameId);
                } else if (gameAtTimeout != null && gameAtTimeout.status == GameStatus.WAITING && gameAtTimeout.player_ids.length >= 2) {
                    System.out.println("Lobby " + gameId + " has enough players. Initiating game start.");
                    initiateGameStart(gameAtTimeout);
                }

                firstPlayerLobbyTimeoutTasks.remove(gameId);
            }
        }, this.gameLobbyWaitingTime, TimeUnit.SECONDS);

        firstPlayerLobbyTimeoutTasks.put(gameId, timeoutTask);
        System.out.println("Scheduled server-side timeout task for first player " + firstPlayerId + " in lobby " + gameId);
    }

    private void cancelFirstPlayerTimeout(int gameId) {
        ScheduledFuture<?> timeoutTask = firstPlayerLobbyTimeoutTasks.remove(gameId);

        if (timeoutTask != null) {
            timeoutTask.cancel(false);

            System.out.println("Cancelled first player timeout for lobby " + gameId);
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

    // Helper method for pre-game round functions
    private void initiateGameStart(GameModel game) {
        final int gameId = game.game_id;

        System.out.println("[GAME START] Initiating game: " + gameId);

        cancelFirstPlayerTimeout(gameId);

        if (game.status != GameStatus.WAITING || game.player_ids.length < 2) {
            System.out.println("Cannot start game " + gameId + ". Pre-conditions not met. Status: " + game.status + ", Players: " + game.player_ids.length);
            return;
        }

        game.status = GameStatus.IN_PROGRESS;
        System.out.println("Game " + gameId + " status set to IN_PROGRESS.");

        System.out.println("Notifying " + game.player_ids.length + " players in game " + gameId + " about game start.");

        for (int playerIdInGame : game.player_ids) {
            GameCallback callback = playerCallbacks.get(playerIdInGame);

            if (callback != null) {
                try {
                    callback.onGameStart(game);
                } catch (Exception e) {
                    System.err.println("Error sending onGameStart to player " + playerIdInGame + " for game " + gameId + ": " + e.getMessage());
                }
            } else {
                System.err.println("Callback not found for player " + playerIdInGame + " in game " + gameId + " during start notification.");
            }
        }
        System.out.println("Game " + gameId + " start notifications sent to all players.");

        // TODO: Game round functionalties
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
