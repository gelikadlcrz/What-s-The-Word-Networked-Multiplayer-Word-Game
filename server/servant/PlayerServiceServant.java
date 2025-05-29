package servant;

import common.exceptions.AuthenticationFailedException;
import common.exceptions.GameLobbyTimeoutException;
import common.exceptions.IsLoggedInException;
import common.model.game.Game;
import common.model.player.Player;
import common.services.game.GameCallback;
import common.services.player.PlayerServicePOA;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class PlayerServiceServant extends PlayerServicePOA {

    // Instance variables for managing player and game sessions
    private final Map<String, Player> registeredPlayersByUsername; // Key = username, value = Player
    private final Map<Integer, Player> registeredPlayersByID;
    private final Map<Integer, Boolean> loggedInPlayers;
    private final Map<Integer, GameCallback> playerCallbacks;
    private final AtomicInteger player_idCounter;

    // Instance variables for lobbies and active games (WAITING or IN_PROGRESS)
    private final Map<Integer, Game> games;
    private final Map<Integer, Long> playerToGameMap;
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
    public Player login(String username, String password, GameCallback callback) throws AuthenticationFailedException, IsLoggedInException {
        try {
            if (username == null || password == null) {
                System.out.println("Username or password cannot be empty.");
                throw new AuthenticationFailedException("Username/password cannot be null");
            }

            String usernameInput = username.trim();
            Player storedPlayer = registeredPlayersByUsername.get(usernameInput);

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

            Player returnPlayer = new Player(
                    storedPlayer.player_id,
                    storedPlayer.username,
                    "",
                    storedPlayer.totalWinCount
            );

            loggedInPlayers.put(storedPlayer.player_id, true);

            if (callback != null) {
                playerCallbacks.put(storedPlayer.player_id, callback);
                System.out.println("Callback for Player ID: " + storedPlayer.player_id + " registered.");
            }

            System.out.println("\nPlayer " + username + " has logged in.");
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
        return 0;
    }

    @Override
    public Player[] getLeaderboard(int topN) {
        return new Player[0];
    }

    // TESTER
    private void testPlayer(String username, String password) {
        Player player = new Player();
        player.player_id = player_idCounter.getAndIncrement();
        player.username = username;
        player.password = password;
        player.totalWinCount = 0;

        registeredPlayersByUsername.put(username, player);
        registeredPlayersByID.put(player.player_id, player);
    }
}
