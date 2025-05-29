package servant;

import common.exceptions.InvalidInputException;
import common.model.game.GuessResult;
import common.services.game.GameServicePOA;

public class GameServiceServant extends GameServicePOA {

    @Override
    public GuessResult makeGuess(int game_id, int player_id, String letterGuess) throws InvalidInputException {
        return null;
    }

    @Override
    public boolean leaveGame(int game_id, int player_id) {
        return false;
    }
}
