package servant;

import common.exceptions.AuthenticationFailedException;
import common.exceptions.InvalidInputException;
import common.model.admin.Admin;
import common.model.game.Game;
import common.model.player.Player;
import common.services.admin.AdminServicePOA;

public class AdminServiceServant extends AdminServicePOA {

    @Override
    public Admin login(String username, String password) throws AuthenticationFailedException {
        return null;
    }

    @Override
    public boolean logoutAdmin(int admin_id) {
        return false;
    }

    @Override
    public Player createPlayer(String username, String password) throws InvalidInputException {
        return null;
    }

    @Override
    public Player getPlayerDetails(int playerId) {
        return null;
    }

    @Override
    public Player[] getAllPlayers() {
        return new Player[0];
    }

    @Override
    public Player[] searchPlayers(String username) {
        return new Player[0];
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
    public Game[] getGameHistory() {
        return new Game[0];
    }
}
