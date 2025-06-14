package servant;

import common.exceptions.AuthenticationFailedException;
import common.exceptions.InvalidInputException;
import common.model.admin.AdminModel;
import common.model.game.GameModel;
import common.model.player.PlayerModel;
import common.services.admin.AdminServicePOA;
import database.DB;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import static database.DB.con;

public class AdminServiceServant extends AdminServicePOA {

    private Connection connection = con;

    public AdminServiceServant() {
    }

    @Override
    public AdminModel login(String username, String password) throws AuthenticationFailedException {
        String sql = "SELECT admin_id, username FROM admin WHERE username = ? AND password = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    AdminModel admin = new AdminModel();
                    admin.admin_id = rs.getInt("admin_id");
                    admin.username = rs.getString("username");
                    // Password not returned for security
                    return admin;
                } else {
                    throw new AuthenticationFailedException("Invalid admin credentials");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new AuthenticationFailedException("Database error during login");
        }
    }

    @Override
    public boolean logoutAdmin(int admin_id) {
        return true;
    }

    //TODO setting of default pfp
    @Override
    public PlayerModel createPlayer(String username, String password) throws InvalidInputException {
        // Check if username exists
        try {
            if (usernameExists(username)) {
                throw new InvalidInputException("Username already exists");
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        String sql = "INSERT INTO players (pfp, username, password, wins, loggedin) VALUES (NULL, ?, ?, 0, 0)";
        try (PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            int affectedRows = stmt.executeUpdate();

            if (affectedRows == 0) {
                throw new SQLException("Creating player failed, no rows affected");
            }

            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    PlayerModel player = new PlayerModel();
                    player.player_id = generatedKeys.getInt(1);
                    player.username = username;
                    player.password = password;
                    player.totalWinCount = 0;
                    return player;
                } else {
                    throw new SQLException("Creating player failed, no ID obtained");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new InvalidInputException("Error creating player: " + e.getMessage());
        }
    }

    @Override
    public PlayerModel getPlayerDetails(int playerId) {
        String sql = "SELECT * FROM players WHERE player_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, playerId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    PlayerModel player = new PlayerModel();
//                    player.pfp = rs.getBytes("pfp");
                    player.player_id = rs.getInt("player_id");
                    player.username = rs.getString("username");
                    player.password = rs.getString("password");
                    player.totalWinCount = rs.getInt("wins");
//                    player.loggedIn = rs.getInt("loggedin");
                    return player;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public PlayerModel[] getAllPlayers() {
        List<PlayerModel> players = new ArrayList<>();
        String sql = "SELECT * FROM players";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                PlayerModel player = new PlayerModel();
//                player.pfp = rs.getBytes("pfp");
                player.player_id = rs.getInt("player_id");
                player.username = rs.getString("username");
                player.password = rs.getString("password");
                player.totalWinCount = rs.getInt("wins");
//                player.loggedIn = rs.getInt("loggedin");
                players.add(player);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return players.toArray(new PlayerModel[0]);
    }

    @Override
    public PlayerModel[] searchPlayers(String username) {
        List<PlayerModel> players = new ArrayList<>();
        String sql = "SELECT * FROM players WHERE username LIKE ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, "%" + username + "%");
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    PlayerModel player = new PlayerModel();
//                    player.pfp = rs.getBytes("pfp");
                    player.player_id = rs.getInt("player_id");
                    player.username = rs.getString("username");
                    player.password = rs.getString("password");
                    player.totalWinCount = rs.getInt("wins");
//                    player.loggedIn = rs.getInt("loggedin");
                    players.add(player);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return players.toArray(new PlayerModel[0]);
    }

    @Override
    public boolean updatePlayerDetails(int playerId, String username, String password) throws InvalidInputException {
        // Check if new username is taken by another player
        try {
            if (usernameExists(username, playerId)) {
                throw new InvalidInputException("Username already exists");
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }

        String sql = "UPDATE players SET username = ?, password = ? WHERE player_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, password);
            stmt.setInt(3, playerId);
            int affectedRows = stmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new InvalidInputException("Error updating player: " + e.getMessage());
        }
    }
    @Override
    public boolean deletePlayer(int playerId) {
        String sql = "DELETE FROM players WHERE player_id = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, playerId);
            int affectedRows = stmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    @Override
    public boolean setGameLobbyWaitingDuration(int durationInSeconds) throws InvalidInputException {
        if (durationInSeconds <= 0) {
            throw new InvalidInputException("Duration must be positive");
        }

        // Get current round duration from latest settings
        int currentRoundDuration = getGameRoundDuration();
        return insertGameSettings(currentRoundDuration, durationInSeconds);
    }

    @Override
    public int getGameLobbyWaitingDuration() {
        String sql = "SELECT waiting_duration FROM game_settings ORDER BY created_at DESC LIMIT 1";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt("waiting_duration");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0; // Default if no settings found
    }

    @Override
    public boolean setGameRoundDuration(int durationInSeconds) throws InvalidInputException {
        if (durationInSeconds <= 0) {
            throw new InvalidInputException("Duration must be positive");
        }

        // Get current waiting duration from latest settings
        int currentWaitingDuration = getGameLobbyWaitingDuration();
        return insertGameSettings(durationInSeconds, currentWaitingDuration);
    }

    @Override
    public int getGameRoundDuration() {
        String sql = "SELECT game_round_duration FROM game_settings ORDER BY created_at DESC LIMIT 1";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt("game_round_duration");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0; // Default if no settings found
    }
    public boolean resetGameSettings() {
        String sql = "SELECT game_round_duration, waiting_duration FROM game_settings WHERE settings_id = 1";

        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            if (rs.next()) {
                int defaultRoundDuration = rs.getInt("game_round_duration");
                int defaultWaitingDuration = rs.getInt("waiting_duration");

                // Insert new settings record with the default values
                return insertGameSettings(defaultRoundDuration, defaultWaitingDuration);
            } else {
                // Handle case where default settings (id=1) don't exist
                System.err.println("Default game settings (settings_id=1) not found!");
                return false;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public GameModel[] getGameHistory() {
        return new GameModel[0];
    }

    // Helper Methods
    private boolean usernameExists(String username) throws SQLException {
        return usernameExists(username, -1);
    }

    private boolean usernameExists(String username, int excludePlayerId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM players WHERE username = ? AND player_id != ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setInt(2, excludePlayerId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1) > 0;
                }
            }
        }
        return false;
    }

    private boolean insertGameSettings(int roundDuration, int waitingDuration) {
        String sql = "INSERT INTO game_settings (game_round_duration, waiting_duration) VALUES (?, ?)";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setInt(1, roundDuration);
            stmt.setInt(2, waitingDuration);
            int affectedRows = stmt.executeUpdate();
            return affectedRows > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}