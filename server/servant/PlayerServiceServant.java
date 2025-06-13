package servant;

import common.exceptions.AuthenticationFailedException;
import common.exceptions.GameLobbyTimeoutException;
import common.exceptions.IsLoggedInException;
import common.model.game.GameModel;
import common.model.game.GameRound;
import common.model.game.GameStatus;
import common.model.game.GuessResult;
import common.model.player.PlayerModel;
import common.services.game.GameCallback;
import common.services.player.PlayerServicePOA;
import database.DB;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class PlayerServiceServant extends PlayerServicePOA {

    DB database = new DB();

    private GameServiceServant gameService;

    // Instance variables for managing player and game sessions
    private final Map<Integer, Boolean> loggedInPlayers;
    private final Map<Integer, GameCallback> playerCallbacks;

    private final Map<Integer, PlayerModel> activePlayerCache;

    // Instance variables for lobbies and active games (WAITING or IN_PROGRESS)
    private final Map<Integer, GameModel> games;
    private final Map<Integer, Integer> playerToGameMap;
    private final AtomicInteger game_idCounter;

    private static final int MAX_PLAYERS_PER_GAME = 5;

    private final ScheduledExecutorService lobbyTimeoutScheduler;
    private final Map<Integer, ScheduledFuture<?>> lobbyReadyCheckTasks;

    private final Set<String> endedRounds = Collections.synchronizedSet(new HashSet<>());

    public PlayerServiceServant() {
        loggedInPlayers = new ConcurrentHashMap<>();
        playerCallbacks = new ConcurrentHashMap<>();

        activePlayerCache = new ConcurrentHashMap<>();

        games = new ConcurrentHashMap<>();
        playerToGameMap = new ConcurrentHashMap<>();
        game_idCounter = new AtomicInteger(1);

        lobbyTimeoutScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "GameTimerScheduler");
            t.setDaemon(true);
            return t;
        });

        lobbyReadyCheckTasks = new ConcurrentHashMap<>();
    }

    // Used for the words.txt file loading
    public void setGameService(GameServiceServant gameService) {
        this.gameService = gameService;
    }

    @Override
    public PlayerModel login(String username, String password, GameCallback callback) throws AuthenticationFailedException, IsLoggedInException {
        try {
            if (username == null || password == null) {
                System.out.println("Username or password cannot be empty.");
                throw new AuthenticationFailedException("Username/password cannot be null");
            }

            String usernameInput = username.trim();

            for (PlayerModel cachedPlayer : activePlayerCache.values()) {
                if (cachedPlayer.username.equalsIgnoreCase(usernameInput)) {
                    System.out.println("[LOGIN FAILED] User: " + usernameInput + " is already logged in.");
                    throw new IsLoggedInException("User " + usernameInput + " is already logged in.");
                }
            }

            PlayerModel authenticatedPlayer = database.authenticatePlayer(usernameInput, password);

            if (authenticatedPlayer == null) {
                System.out.println("[LOGIN FAILED] Invalid credentials for: " + usernameInput);
                throw new AuthenticationFailedException("Invalid username or password.");
            }

            if (loggedInPlayers.getOrDefault(authenticatedPlayer.player_id, false)) {
                System.out.println("[LOGIN FAILED] User ID " + authenticatedPlayer.player_id + " is marked as logged in.");
                throw new IsLoggedInException("User " + usernameInput + " is currently logged in.");
            }

            loggedInPlayers.put(authenticatedPlayer.player_id, true);
            activePlayerCache.put(authenticatedPlayer.player_id, authenticatedPlayer); // cache player data

            System.out.println("\n[LOGIN] Player " + authenticatedPlayer.username + " (ID: " + authenticatedPlayer.player_id + ") has logged in.");

            if (callback != null) {
                playerCallbacks.put(authenticatedPlayer.player_id, callback);
                System.out.println("[LOGIN] Callback for Player " + authenticatedPlayer.player_id + " has been registered.");
            }

            return authenticatedPlayer;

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
        System.out.println("\n[LOGOUT] Player ID: " + player_id + " logging out...");

        if (!loggedInPlayers.containsKey(player_id)) {
            System.err.println("[LOGOUT FAILED] Player ID " + player_id + " was not found in the list of logged-in players.");
            return true;
        }

        Integer gameId = playerToGameMap.get(player_id);
        if (gameId != null) {
            System.out.println("[LOGOUT] Player " + player_id + " is in game " + gameId + ". Forcing them to leave.");
            try {
                leaveGameInternal(gameId, player_id);
            } catch (Exception e) {
                System.err.println("[LOGOUT] Error while forcing player " + player_id + " to leave game " + gameId + ": " + e.getMessage());
            }
        }

        PlayerModel loggedOutPlayer = activePlayerCache.get(player_id);

        loggedInPlayers.remove(player_id);
        activePlayerCache.remove(player_id);
        playerCallbacks.remove(player_id);

        if (loggedOutPlayer != null) {
            System.out.println("[LOGOUT SUCCESS] Player " + loggedOutPlayer.username + " (ID: " + player_id + ") has been logged out.");
        } else {
            System.out.println("[LOGOUT SUCCESS] Player ID " + player_id + " has been logged out.");
        }

        return true;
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
            System.err.println("Error: Player " + playerId + " is not logged in.");
            throw new org.omg.CORBA.NO_PERMISSION("Player " + playerId + " is not logged in.");
        }

        PlayerModel playerDetails = activePlayerCache.get(playerId);
        GameCallback playerCallback = playerCallbacks.get(playerId);

        if (playerDetails == null || playerCallback == null) {
            System.err.println("  Error: Player details or callback missing for player " + playerId);
            playerDetails = database.getPlayerById(playerId);
            if(playerDetails != null) activePlayerCache.put(playerId, playerDetails);
            else throw new org.omg.CORBA.INTERNAL("Player data incomplete for player " + playerId);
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
                        PlayerModel otherPlayer = activePlayerCache.get(pIdInLobby);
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
        System.out.println("Player " + joiningPlayerDetails.username + " joining existing lobby ID: " + lobbyToJoin.game_id +
                " (current players: " + lobbyToJoin.player_ids.length + "/" + MAX_PLAYERS_PER_GAME + ")");

        List<Integer> idsOfPlayersAlreadyInLobby = Arrays.stream(lobbyToJoin.player_ids).boxed().collect(Collectors.toList());

        List<Integer> allPlayerIdsNow = new ArrayList<>(idsOfPlayersAlreadyInLobby);
        allPlayerIdsNow.add(joiningPlayerId);

        lobbyToJoin.player_ids = allPlayerIdsNow.stream().mapToInt(Integer::intValue).toArray();
        playerToGameMap.put(joiningPlayerId, lobbyToJoin.game_id);

        notifyPlayersOfNewJoiner(idsOfPlayersAlreadyInLobby, joiningPlayerDetails);
        notifyNewJoinerOfExistingPlayers(joiningPlayerCallback, idsOfPlayersAlreadyInLobby);

        if (lobbyToJoin.player_ids.length >= MAX_PLAYERS_PER_GAME) {
            System.out.println("Lobby " + lobbyToJoin.game_id + " is now full (" + lobbyToJoin.player_ids.length + "/" + MAX_PLAYERS_PER_GAME + "). Initiating game start.");

            cancelLobbyReadyCheck(lobbyToJoin.game_id);
            initiateGameStart(lobbyToJoin);
        } else {
            System.out.println("Lobby " + lobbyToJoin.game_id + " now has " + lobbyToJoin.player_ids.length + " players. Waiting for lobby timeout and other players.");
        }

        return lobbyToJoin.game_id;
    }

    private int createNewLobby(PlayerModel firstPlayerDetails) {
        int firstPlayerId = firstPlayerDetails.player_id;
        System.out.println("No active lobby found. Player " + firstPlayerDetails.username + " creating new lobby.");

        int currentLobbyTime = database.getLatestGameLobbyWaitTime();
        int currentRoundTime = database.getLatestGameRoundDuration();

        final int newGameId = game_idCounter.getAndIncrement();
        GameModel newGame = new GameModel();
        newGame.game_id = newGameId;
        newGame.player_ids = new int[]{firstPlayerId};
        newGame.status = GameStatus.WAITING;

        newGame.waitingDuration = currentLobbyTime;
        newGame.gameRoundDuration = currentRoundTime;

        newGame.currentRoundNumber = 0;
        newGame.roundsPlayed = new GameRound[0];
        newGame.gameWinner_id = -1;

        games.put(newGameId, newGame);
        playerToGameMap.put(firstPlayerId, newGameId);
        System.out.println("New lobby created with ID: " + newGameId);

        scheduleLobbyReadyCheck(newGame, firstPlayerId);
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
            PlayerModel existingPlayerDetails = activePlayerCache.get(existingPlayerId);

            if (existingPlayerDetails != null) {
                try {
                    newJoinerCallback.onPlayerJoined(existingPlayerDetails);
                } catch (Exception e) {
                    System.err.println("Error notifying new joiner about existing player " + existingPlayerId + ": " + e.getMessage());
                }
            }
        }
    }

    private void scheduleLobbyReadyCheck(GameModel game, int firstPlayerId) {
        final int gameId = game.game_id;
        cancelLobbyReadyCheck(gameId);

        System.out.println("Lobby timeout timer has started for game " + gameId + " (initiated by player " + firstPlayerId + ").");

        ScheduledFuture<?> readyCheckTask = lobbyTimeoutScheduler.schedule(() -> {
            synchronized (games) {
                GameModel gameAtCheckTime = games.get(gameId);

                if (gameAtCheckTime == null) {
                    System.out.println("[LOBBY READY CHECK] Game " + gameId + " no longer exists. Task aborted.");
                } else if (gameAtCheckTime.status != GameStatus.WAITING) {
                    System.out.println("[LOBBY READY CHECK] Game " + gameId + " status is " + gameAtCheckTime.status +
                            " (not WAITING). Task aborted.");
                } else {
                    if (gameAtCheckTime.player_ids.length < 2) {
                        System.out.println("[LOBBY READY CHECK] Game " + gameId + " timed out. Sending onError callback...");

                        for (int pIdInLobby : gameAtCheckTime.player_ids) {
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
                    } else {
                        System.out.println("[LOBBY READY CHECK] Game " + gameId + " lobby timeout has finished. Proceeding to game start.");
                        initiateGameStart(gameAtCheckTime);
                    }
                }
                lobbyReadyCheckTasks.remove(gameId);
            }
        }, game.waitingDuration, TimeUnit.SECONDS);

        lobbyReadyCheckTasks.put(gameId, readyCheckTask);
    }


    private void cancelLobbyReadyCheck(int gameId) {
        ScheduledFuture<?> readyCheckTask = lobbyReadyCheckTasks.remove(gameId);
        if (readyCheckTask != null) {
            boolean cancelled = readyCheckTask.cancel(false);

            /* if (cancelled) {
                System.out.println("Cancelled 10-second lobby ready check for game " + gameId);
            } */
        }
    }

    // Helper method for leaveGame() from GameService
    public void leaveGameInternal(int gameId, int playerIdLeaving) throws Exception {
        System.out.println("[LEAVE GAME] Player " + playerIdLeaving + " attempting to leave game: " + gameId);

        if (!loggedInPlayers.getOrDefault(playerIdLeaving, false)) {
            System.err.println("Player " + playerIdLeaving + " is not logged in. Cannot leave game.");
            throw new org.omg.CORBA.NO_PERMISSION("Player " + playerIdLeaving + " is not logged in.");
        }

        PlayerModel leavingPlayerDetails = activePlayerCache.get(playerIdLeaving);
        if (leavingPlayerDetails == null) {
            System.err.println("Player " + playerIdLeaving + " details not found");
        }

        synchronized (games) {
            GameModel game = games.get(gameId);

            if (game == null) {
                playerToGameMap.remove(playerIdLeaving); // SAFE REMOVE
                return;
            }

            Integer playerCurrentGameId = playerToGameMap.get(playerIdLeaving);
            if (playerCurrentGameId == null || !playerCurrentGameId.equals(gameId)) {
                System.err.println("Player " + playerIdLeaving + " is not mapped to game " + gameId +
                        " (or mapped to a different game: " + playerCurrentGameId + "). Cannot leave this game.");
            }

            List<Integer> playerList = new ArrayList<>(Arrays.stream(game.player_ids).boxed().collect(Collectors.toList()));
            boolean removed = playerList.remove(Integer.valueOf(playerIdLeaving));

            if (!removed) {
                playerToGameMap.remove(playerIdLeaving);
                return;
            }

            game.player_ids = playerList.stream().mapToInt(i -> i).toArray();
            playerToGameMap.remove(playerIdLeaving);

            System.out.println("Player " + (leavingPlayerDetails != null ? leavingPlayerDetails.username : playerIdLeaving) +
                    " has left game " + gameId + ". Remaining players: " + game.player_ids.length);

            if (leavingPlayerDetails != null) {
                for (int remainingPlayerId : game.player_ids) {
                    GameCallback callback = playerCallbacks.get(remainingPlayerId);

                    if (callback != null) {
                        try {
                            callback.onPlayerLeft(leavingPlayerDetails);
                        } catch (Exception e) {
                            System.err.println("Error notifying player " + remainingPlayerId + " about player " +
                                    leavingPlayerDetails.username + " leaving: " + e.getMessage());
                        }
                    }
                }
            }

            if (game.status == GameStatus.WAITING) {
                if (game.player_ids.length == 0) { // empty lobby
                    System.out.println("Lobby " + gameId + " is now empty. Discarding lobby...");
                    cancelLobbyReadyCheck(gameId);
                    games.remove(gameId);
                } else if (game.player_ids.length == 1) {
                    int soleRemainingPlayerId = game.player_ids[0];

                    cancelLobbyReadyCheck(gameId);
                    scheduleLobbyReadyCheck(game, soleRemainingPlayerId);
                }
            } else if (game.status == GameStatus.IN_PROGRESS) {
                if (game.player_ids.length < 2) {
                    System.out.println("1 player remaining... Ending game...");

                    gameInsufficientPlayers(game, playerIdLeaving, leavingPlayerDetails);
                }

            }
        }
    }

    private void gameInsufficientPlayers(GameModel game, int playerIdWhoLeft, PlayerModel leavingPlayerDetails) {
        game.status = GameStatus.COMPLETED;
        System.out.println("Game " + game.game_id + " marked COMPLETED due to insufficient players.");

        PlayerModel winner = null;
        if (game.player_ids.length == 1) {
            winner = activePlayerCache.get(game.player_ids[0]);
            if (winner != null) {
                game.gameWinner_id = winner.player_id;
                System.out.println("Player " + winner.username + " (ID: " + winner.player_id + ") wins by default.");

                database.incrementPlayerWins(winner.player_id);
            }
        } else {
            System.out.println("Game " + game.game_id + " ends with no winner as all players left or number of players is not 1.");
            game.gameWinner_id = -1;
        }

        GameCallback leavingPlayerCb = playerCallbacks.get(playerIdWhoLeft); // notify leaving player
        if (winner != null && winner.player_id != playerIdWhoLeft) {
            GameCallback winnerCb = playerCallbacks.get(winner.player_id);
            if (winnerCb != null) {
                try {
                    System.out.println("Notifying winner " + winner.username + " (ID: " + winner.player_id + ") of game end.");
                    winnerCb.onGameEnd(game, winner);
                } catch (Exception e) {
                    System.err.println("Error notifying winner " + winner.player_id + " of game end: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }
        playerToGameMap.remove(playerIdWhoLeft);

        for (int pId : game.player_ids) {
            playerToGameMap.remove(pId);
        }

        if (leavingPlayerDetails != null) {
            playerToGameMap.remove(leavingPlayerDetails.player_id); // cleanup
        }

        games.remove(game.game_id); // clean up the game from active games list
    }

    // Helper method for pre-game round functions
    private void initiateGameStart(GameModel game) {
        final int gameId = game.game_id;

        System.out.println("\n[GAME START] Initiating game: " + gameId);

        cancelLobbyReadyCheck(gameId);

        if (game.status != GameStatus.WAITING || game.player_ids.length < 2) {
            System.out.println("Cannot start game " + gameId + ". Pre-conditions not met. Status: " + game.status + ", Players: " + game.player_ids.length);
            return;
        }

        game.status = GameStatus.IN_PROGRESS;
        System.out.println("Game " + gameId + " status set to IN_PROGRESS.");

        System.out.println("Notifying " + game.player_ids.length + " players in game " + gameId + " about game start.");


        System.out.println("player ids: " + Arrays.toString(game.player_ids));

        game = setPlayerModel(game);


        // Check the state of the game model and players
        System.out.println("Game Model: " + game.game_id);
        System.out.println("Players: " + Arrays.toString(game.players));

        GameModel gameNew = setRoundDetails(game);

        for (int playerIdInGame : game.player_ids) {
            GameCallback callback = playerCallbacks.get(playerIdInGame);

            if (callback != null) {
                try {
                    callback.onGameStart(gameNew); // Notifies clients about game starting and will be leaving lobby to switch to game view
                } catch (Exception e) {
                    System.err.println("Error sending onGameStart to player " + playerIdInGame + " for game " + gameId + ": " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                System.err.println("Callback not found for player " + playerIdInGame + " in game " + gameId + " during start notification.");
            }
        }
        System.out.println("Game " + gameId + " start notifications sent to all players.");

        // TODO: Game round functionalties
    }

    //for game leaderBoard
    private GameModel setPlayerModel(GameModel gameModel) {
        List<PlayerModel> players = new ArrayList<>();

        for (long playerId : gameModel.player_ids) {
            PlayerModel fullPlayer = activePlayerCache.get((int)playerId);
            if (fullPlayer != null) {
                PlayerModel basicPlayer = new PlayerModel();
                basicPlayer.player_id = fullPlayer.player_id;
                basicPlayer.username = fullPlayer.username;
                basicPlayer.password = ""; // or null if password is not needed
                basicPlayer.totalWinCount = 0; // or use fullPlayer.totalWinCount if needed

                players.add(basicPlayer);
            } else {
                System.err.println("PlayerModel not found for player ID: " + playerId);
            }
        }

        gameModel.players = players.toArray(new PlayerModel[0]);

        return gameModel;
    }




    private GameModel setRoundDetails(GameModel gameModel) {
        // Ensure roundsPlayed is initialized
        if (gameModel.roundsPlayed == null) {
            gameModel.roundsPlayed = new GameRound[0];
        }

        // Create a new round
        GameRound newRound = new GameRound();
        newRound.roundNumber = gameModel.currentRoundNumber + 1;

        try {
            newRound.wordToGuess = gameService.getNextUniqueWord(gameModel.game_id);
        } catch (IllegalStateException e) {
            System.err.println("Could not get a new word for game " + gameModel.game_id + ": " + e.getMessage());
            return gameModel;
        }

        // Check if the wordToGuess is valid
        if (newRound.wordToGuess == null || newRound.wordToGuess.isEmpty()) {
            System.err.println("[ROUND SET] No valid word to guess for round " + newRound.roundNumber);
            return gameModel; // Return early if no valid word
        }

        gameModel.currentRoundNumber = newRound.roundNumber;

        // Ensure roundsPlayed can grow
        List<GameRound> updatedRounds = new ArrayList<>(Arrays.asList(gameModel.roundsPlayed));
        updatedRounds.add(newRound);  // Append new round

        gameModel.roundsPlayed = updatedRounds.toArray(new GameRound[0]); // Convert back to array if needed

        System.out.println("\n[ROUND SET] Round " + newRound.roundNumber + " initialized for Game " + gameModel.game_id + " with word: " + newRound.wordToGuess);

        // Update the game model in the map
        games.put(gameModel.game_id, gameModel);

        //set the duration of the round
        gameModel.gameRoundDuration = getGameDurationConfiguration();

        return gameModel;
    }




    public synchronized void onRoundWin(long game_id, long player_id) {
        GameModel gameModel = games.get((int) game_id);

        // Set the round winner
        games.get((int) game_id).roundsPlayed[gameModel.currentRoundNumber - 1].roundWinner_id = (int) player_id;

        // Increment the win count of the winning player
        for (PlayerModel player : gameModel.players) {
            if (player.player_id == player_id) {
                player.totalWinCount += 1;
                System.out.println("Updated win count for " + player.username + ": " + player.totalWinCount);
                break;
            }
        }

        // Proceed to round end logic
        onRoundEnd(game_id, gameModel.currentRoundNumber);
    }

    public synchronized void onRoundEnd(long game_id, int round) {
        String roundKey = game_id + "-" + round;

        // If round already ended, skip
        if (!endedRounds.add(roundKey)) {
            return;
        }

        GameModel gameModel = games.get((int) game_id);
        if (gameModel == null) {
            // System.err.println("[ROUND END] Game ID " + game_id + " not found.");
            return;
        }

        if (gameModel.roundsPlayed.length < round || gameModel.roundsPlayed[round - 1].roundEnded) {
            System.err.println("[ROUND END] Skipping duplicate or invalid call for round: " + round);
            return;
        }

        GameRound endedRound = gameModel.roundsPlayed[round - 1];

        if(endedRound.roundEnded) {
            System.out.println("[ROUND END] Skipping duplicate call for round: " + round);
            return;
        }

        endedRound.roundEnded = true;

        checkForGameWinner(gameModel);

        if (gameModel.status == GameStatus.COMPLETED) {
            System.out.println("[GAME END] Game " + game_id + " has concluded. Cleaning up.");
            games.remove((int) game_id);
            for (int player_id : gameModel.player_ids) {
                playerToGameMap.remove(player_id);
            }
            return;
        }

        System.out.println("[ROUND END] Round " + round + " ended. Winner: " + endedRound.roundWinner_id + ". Preparing for the next round.");
        setRoundDetails(gameModel);

        for (int playerId : gameModel.player_ids) {
            GameCallback callback = playerCallbacks.get(playerId);
            if (callback != null) {
                try {
                    callback.onRoundEnd(endedRound, gameModel);
                } catch (Exception e) {
                    System.err.println("[ROUND END] Failed to notify player " + playerId + ": " + e.getMessage());
                }
            } else {
                System.err.println("[ROUND END] No callback for player ID " + playerId);
            }
        }

        System.out.println("[ROUND END] Callback sent for Round " + endedRound.roundNumber + ". Next round will be " + gameModel.currentRoundNumber + ".");
    }


    public GuessResult onLetterGuess(int game_id, int player_id, String letterGuess) {
        GameModel gameModel = games.get(game_id);
        int currentRound = gameModel.roundsPlayed.length;
        String currentWord = gameModel.roundsPlayed[currentRound - 1].wordToGuess;

        char letter = Character.toUpperCase(letterGuess.charAt(0));
        boolean matchFound = false;

        // Example: currentWord = "HELLO", initialize letterState as ['*', '*', '*', '*', '*']
        char[] letterState = new char[currentWord.length()];
        Arrays.fill(letterState, '*');

        // Reveal correct letter(s)
        for (int i = 0; i < currentWord.length(); i++) {
            if (Character.toUpperCase(currentWord.charAt(i)) == letter) {
                matchFound = true;
                letterState[i] = currentWord.charAt(i); // Preserve original case if needed
            }
        }

        boolean isCorrect = matchFound;
        int timestamp = (int) 0; // Placeholder — consider using actual time if needed
        GuessResult guessResult = new GuessResult(player_id, letterGuess, isCorrect, timestamp);

        // Convert char[] back to string to send to player
        String updatedLetterState = new String(letterState);

        // Notify only the guessing player
        GameCallback callback = playerCallbacks.get(player_id);
        if (callback != null) {
            try {
                callback.onGuessResult(guessResult, updatedLetterState);
            } catch (Exception e) {
                System.err.println("[LETTER GUESS] Failed to notify player " + player_id + ": " + e.getMessage());
            }
        } else {
            System.err.println("[LETTER GUESS] No callback for player ID " + player_id);
        }

        return guessResult;
    }

    // Revised checkForGameWinner to utilize onRoundWin()
    public void checkForGameWinner(GameModel gameModel) {
        for (PlayerModel playerInGame : gameModel.players) {
            if (playerInGame.totalWinCount >= 3) {
                System.out.println("[GAME WINNER] Player " + playerInGame.username + " has won the game!");

                gameModel.gameWinner_id = playerInGame.player_id;
                gameModel.status = GameStatus.COMPLETED;

                PlayerModel winnerDetails = activePlayerCache.get(playerInGame.player_id);

                // TODO: Add win to database
                System.out.println("Recording game win in database for player ID: " + winnerDetails.player_id);
                boolean success = database.incrementPlayerWins(winnerDetails.player_id);

                if (!success) {
                    System.err.println("[DATABASE ERROR] Failed to update win counter for player: " + winnerDetails.player_id);
                }

                for (int playerId : gameModel.player_ids) {
                    GameCallback callback = playerCallbacks.get(playerId);
                    if (callback != null) {
                        try {
                            callback.onGameEnd(gameModel, winnerDetails);
                        } catch (Exception e) {
                            System.err.println("Failed to notify player " + playerId + " of game end: " + e.getMessage());
                        }
                    }
                }

                return;
            }
        }
    }

    //TODO: words should be from the set of sample words
    //randomizes random word
/*    private String pickRandomWord() {
        String[] wordPool = {"sunrise", "sunset", "morning", "afternoon", "evening", "night", "dawn", "dusk",
                "midday", "midnight", "twilight", "noon", "daylight", "moonlight", "starry", "breakfast", "lunch",
                "dinner", "coffee", "tea", "work", "play", "relax", "sleep", "dream", "wake", "exercise",
                "sunshine", "cloudy", "rainy", "stormy", "clear", "breeze", "horizon", "glow", "shadows", "light",
                "darkness"};
        int index = new java.util.Random().nextInt(wordPool.length);
        return wordPool[index];
    }*/

    @Override
    public PlayerModel[] getLeaderboard(int topN) {
        return database.viewRanking(topN);
    }

    @Override
    public int getLobbyWaitTimeConfiguration() {
        int waitTime = database.getLatestGameLobbyWaitTime();
        System.out.println("[CONFIG] Client requested lobby waiting time. Sending from DB: " + waitTime + "s");

        return waitTime;
    }

    @Override
    public int getGameDurationConfiguration() {
        int roundTime = database.getLatestGameRoundDuration();
        System.out.println("[CONFIG] Client requested round duration. Sending from DB: " + roundTime + "s");

        return roundTime;
    }
}
