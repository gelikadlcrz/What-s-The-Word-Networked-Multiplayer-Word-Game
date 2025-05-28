package servant;

import common.exceptions.GameLobbyTimeoutException;
import common.exceptions.IsLoggedInException;
import common.model.player.Player;
import common.services.game.GameCallback;
import common.services.player.PlayerServicePOA;

import java.util.HashMap;
import java.util.Map;

public class PlayerServiceServant extends PlayerServicePOA {

    private Map<String, Player> registeredPlayers; // Key = username, value = Player
    private Map<String, Boolean> loggedInPlayers;
    private Map<String, GameCallback> playerCallbacks;
    private Map<String, Long> activeGamesByPlayer;
    private int player_id_counter;

    public PlayerServiceServant() {
        registeredPlayers = new HashMap<>();
        loggedInPlayers = new HashMap<>();
        playerCallbacks = new HashMap<>();
        activeGamesByPlayer = new HashMap<>();
        player_id_counter = 1;

        // test only, player must be read from mysql database
        testPlayer("1", "1");
        testPlayer("2", "2");
    }

    @Override
    public Player login(String username, String password, GameCallback callback) {
        try {
            if (username == null || password == null) {
                throw new IllegalArgumentException("Username/password cannot be null");
            }

            Player storedPlayer = registeredPlayers.get(username.trim());
            if (storedPlayer == null) {
                System.out.println("Login failed - user not found: " + username);
                return null;
            }

            if (!storedPlayer.password.equals(password)) {
                System.out.println("Login failed - wrong password for: " + username);
                return null;
            }

            Player returnPlayer = new Player(
                    storedPlayer.player_id,
                    storedPlayer.username,
                    "",
                    storedPlayer.totalWinCount
            );

            loggedInPlayers.put(username, true);
            if (callback != null) {
                playerCallbacks.put(username, callback);
            }

            System.out.println("\nPlayer " + username + " has logged in."); // log
            return returnPlayer;

        } catch (Exception e) {
            System.err.println("SERVER ERROR in login(): " + e.getMessage());
            e.printStackTrace();
            throw new org.omg.CORBA.UNKNOWN("Login processing error");
        }
    }

    @Override
    public boolean logout(Player player) {
        return false;
    }

    @Override
    public boolean joinGame(int gameId) throws GameLobbyTimeoutException {
        return false;
    }


    @Override
    public Player[] getLeaderboard(int topN) {
        return new Player[0];
    }

    @Override
    public boolean isPlayerLoggedIn(String username) throws IsLoggedInException {
        return false;
    }

    // TESTER
    private void testPlayer(String username, String password) {
        Player player = new Player();
        player.player_id = player_id_counter++;
        player.username = username;
        player.password = password;
        player.totalWinCount = 0;

        registeredPlayers.put(username, player);
        loggedInPlayers.put(username, false);
    }
}
