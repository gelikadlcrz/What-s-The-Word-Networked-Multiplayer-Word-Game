package servant;

import common.exceptions.InvalidInputException;
import common.model.admin.Admin;
import common.model.game.Game;
import common.model.game.WordHistory;
import common.model.player.Player;
import common.services.admin.AdminServicePOA;

public class AdminServiceServant extends AdminServicePOA {

    @Override
    public Admin login(String username, String password) {
        return null;
    }

    @Override
    public Player createPlayer(String username, String password) {
        return null;
    }

    @Override
    public Player getPlayerDetails(int playerId) {
        return null;
    }

    @Override
    public boolean updatePlayerDetails(int playerId, String username, String password) {
        return false;
    }

    @Override
    public boolean deletePlayer(int playerId) {
        return false;
    }

    @Override
    public Player[] searchPlayers(String searchTerm) {
        return new Player[0];
    }

    @Override
    public boolean setGameWaitingDuration(int durationInSeconds) throws InvalidInputException {
        return false;
    }

    @Override
    public boolean setGameRoundDuration(int durationInSeconds) throws InvalidInputException {
        return false;
    }

    @Override
    public Player[] getAllPlayers() {
        return new Player[0];
    }

    @Override
    public Game[] getGameHistory() {
        return new Game[0];
    }

    @Override
    public WordHistory getUsedWords() {
        return null;
    }
}
