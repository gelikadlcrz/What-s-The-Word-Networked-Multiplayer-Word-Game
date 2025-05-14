package servant;

import common.exceptions.GameLobbyTimeoutException;
import common.exceptions.IsLoggedInException;
import common.model.player.Player;
import common.services.game.GameCallback;
import common.services.player.PlayerServicePOA;

public class PlayerServiceServant extends PlayerServicePOA {

    @Override
    public Player login(String username, String password, GameCallback callback) {
        return null;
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
}
