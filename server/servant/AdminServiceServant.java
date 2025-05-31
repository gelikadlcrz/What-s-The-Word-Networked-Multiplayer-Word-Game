package servant;

import common.exceptions.AuthenticationFailedException;
import common.exceptions.InvalidInputException;
import common.model.admin.AdminModel;
import common.model.game.GameModel;
import common.model.player.PlayerModel;
import common.services.admin.AdminServicePOA;

public class AdminServiceServant extends AdminServicePOA {

    @Override
    public AdminModel login(String username, String password) throws AuthenticationFailedException {
        return null;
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
