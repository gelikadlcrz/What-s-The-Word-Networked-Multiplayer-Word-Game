package servant;

import common.exceptions.GameLobbyTimeoutException;
import common.exceptions.InvalidInputException;
import common.model.game.Game;
import common.model.game.GuessResult;
import common.model.player.Player;
import common.services.game.GameCallback;
import common.services.game.GameServicePOA;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class GameServiceServant extends GameServicePOA {

    private Map<Long, Set<GameCallback>> gameCallbacks = new ConcurrentHashMap<>();

    /**
     * Creates a new game if:
     *  - A game is already ongoing
     *  - A game lobby is already full
     * @return
     */
    @Override
    public Game createGame() {


        return null;
    }

    @Override
    public boolean addPlayerToGame(int gameId, Player player, GameCallback callback) throws GameLobbyTimeoutException {
        return false;
    }

    @Override
    public boolean leaveGame(int gameId, Player player) {
        return false;
    }

    @Override
    public GuessResult guessWord(int gameId, Player player, String guess) throws InvalidInputException {
        return null;
    }

    @Override
    public Game[] getActiveGames() {
        return new Game[0];
    }

    @Override
    public boolean startNewRound(int gameId) {
        return false;
    }

    @Override
    public String getNewWord(int gameId) {
        return "";
    }

    @Override
    public void registerCallback(GameCallback callback) {

    }

    @Override
    public void unregisterCallback(GameCallback callback) {

    }
}
