package servant;

import common.exceptions.AuthenticationFailedException;
import common.exceptions.InvalidInputException;
import common.model.admin.AdminModel;
import common.model.game.GameModel;
import common.model.player.PlayerModel;
import common.services.admin.AdminServicePOA;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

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
        return false;
    }

    @Override
    public PlayerModel createPlayer(String username, String password) throws InvalidInputException {
        return null;
    }

    @Override
    public PlayerModel getPlayerDetails(int playerId) {
        return null;
    }

    @Override
    public PlayerModel[] getAllPlayers() {
        return new PlayerModel[0];
    }

    @Override
    public PlayerModel[] searchPlayers(String username) {
        return new PlayerModel[0];
    }

    @Override
    public boolean updatePlayerDetails(int playerId, String username, String password) throws InvalidInputException {
        return false;
    }

    @Override
    public boolean deletePlayer(int playerId) {
        return false;
    }

    @Override
    public boolean setGameLobbyWaitingDuration(int durationInSeconds) throws InvalidInputException {
        return false;
    }

    @Override
    public int getGameLobbyWaitingDuration() {
        return 0;
    }

    @Override
    public boolean setGameRoundDuration(int durationInSeconds) throws InvalidInputException {
        return false;
    }

    @Override
    public int getGameRoundDuration() {
        return 0;
    }

    @Override
    public GameModel[] getGameHistory() {
        return new GameModel[0];
    }
}
