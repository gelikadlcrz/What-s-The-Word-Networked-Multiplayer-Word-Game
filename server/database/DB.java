package database;

import common.model.player.PlayerModel;

import java.io.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class DB {

    public static final Connection con;
    private static final Properties dbProperties = new Properties();

    static {
        try {
            con = establishConnection();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private static Connection establishConnection() throws SQLException {
        try (InputStream input = DB.class.getClassLoader().getResourceAsStream("db.properties")) {
            dbProperties.load(input);
            String dbHost = dbProperties.getProperty("db.host");
            String dbPort = dbProperties.getProperty("db.port");
            String dbUser = dbProperties.getProperty("db.user");
            String dbPassword = dbProperties.getProperty("db.password");
            String dbName = dbProperties.getProperty("db.schema");

            String jdbcUrl = String.format(
                    "jdbc:mysql://%s:%s/%s?useSSL=true&requireSSL=true&allowPublicKeyRetrieval=true",
                    dbHost, dbPort, dbName
            );
            System.out.println("Attempting to connect to database using URL: " + jdbcUrl);
            System.out.println("User: " + dbUser);

            Connection connection = DriverManager.getConnection(jdbcUrl, dbUser, dbPassword);
            System.out.println("Connection to MySQL established successfully!");
            return connection;

        } catch (SQLException sqle) {
            System.err.println("Database connection error:");
            System.err.println("SQL State: " + sqle.getSQLState());
            System.err.println("Error Code: " + sqle.getErrorCode());
            System.err.println("Message: " + sqle.getMessage());

        } catch (Exception e) {
            System.err.println("An unexpected error occurred: " + e.getMessage());
            e.printStackTrace();

        }
        return null;
    }

    // Method to close the database connection
    private static void closeConnection(Connection connection) {
        if (connection != null) {
            try {
                connection.close();
                System.out.println("Database connection closed.");
            } catch (SQLException sqle) {
                System.err.println("Error closing database connection: " + sqle.getMessage());
            }
        }
    }

    public PlayerModel authenticatePlayer(String username, String password) {
        String sql = "SELECT player_id, username, wins FROM players WHERE username = ? AND password = ?";

        try (PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, password);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    int playerId = rs.getInt("player_id");
                    String dbUsername = rs.getString("username");
                    int totalWins = rs.getInt("wins");

                    System.out.println("DB Auth successful for user: " + dbUsername);
                    return new PlayerModel(playerId, dbUsername, "", totalWins);
                } else {
                    System.out.println("DB Auth failed. User: " + username);
                    return null;
                }
            }
        } catch (SQLException sqle) {
            System.err.println("SQL Error: " + sqle.getMessage());
            return null;
        }
    }

    public PlayerModel getPlayerById(int playerId) {
        String sql = "SELECT player_id, username, wins FROM players WHERE player_id = ?";
        try (PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, playerId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String username = rs.getString("username");
                    int totalWins = rs.getInt("wins");
                    return new PlayerModel(playerId, username, "", totalWins);
                }
            }
        } catch (SQLException e) {
            System.err.println("SQL Error fetching player by ID " + playerId + ": " + e.getMessage());
        }
        return null;
    }

    public boolean incrementPlayerWins(int player_id) {
        String sql = "{call IncrementPlayerWins(?)}";

        try (CallableStatement stmt = con.prepareCall(sql)) {
            stmt.setInt(1, player_id);

            stmt.execute();
            return true;
        } catch (SQLException sqle) {
            System.err.println("SQL State: " + sqle.getSQLState());
            System.err.println(sqle.getMessage());
            return false;
        }
    }

    public PlayerModel[] viewRanking(int topN) {
        String sql = "{call ViewRanking(?)}";
        List<PlayerModel> rankingsList = new ArrayList<>();

        try (CallableStatement stmt = con.prepareCall(sql)) {
            stmt.setInt(1, topN);

            boolean hasResults = stmt.execute();

            if (hasResults) {
                try (ResultSet rs = stmt.getResultSet()) {
                    while (rs.next()) {
                        int playerid = rs.getInt("player_id");
                        String username = rs.getString("username");
                        String password = rs.getString("password");
                        int wins = rs.getInt("wins");
                        rankingsList.add(new PlayerModel(playerid, username, password, wins));
                    }
                }
            }

            return rankingsList.toArray(new PlayerModel[0]);
        } catch (SQLException sqle) {
            System.err.println("SQL State: " + sqle.getSQLState());
            System.err.println(sqle.getMessage());
            return null;
        }
    }

    public boolean markAsLoggedOut(int player_id) {
        String sql = "{call MarkAsLoggedOut(?)}";
        try (CallableStatement stmt = con.prepareCall(sql)) {
            stmt.setInt(1, player_id);

            stmt.execute();
            return true;
        } catch (SQLException sqle) {
            System.err.println("SQL State: " + sqle.getSQLState());
            System.err.println(sqle.getMessage());
            return false;
        }
    }

    public int getLatestGameLobbyWaitTime() {
        String sql = "SELECT waiting_duration FROM game_settings ORDER BY created_at DESC LIMIT 1";
        try (Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt("waiting_duration");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return 10; // default
    }

    public int getLatestGameRoundDuration() {
        String sql = "SELECT game_round_duration FROM game_settings ORDER BY created_at DESC LIMIT 1";
        try (Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt("game_round_duration");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return 30; // default
    }

    // Admin CRUD-related SQL statements
    // TODO: getAllPlayers(), updatePfp(), updatePassword(), AddPlayer(), removePlayer()
}
