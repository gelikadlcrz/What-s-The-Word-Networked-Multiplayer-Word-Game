package servant;

import common.exceptions.InvalidInputException;
import common.model.game.GuessResult;
import common.services.game.GameServicePOA;

public class GameServiceServant extends GameServicePOA {

    private PlayerServiceServant playerService;

    public GameServiceServant(PlayerServiceServant playerService) {
        this.playerService = playerService;
    }

    @Override
    public GuessResult makeGuess(int game_id, int player_id, String letterGuess) throws InvalidInputException {
        return null;
    }

    @Override
    public boolean leaveGame(int game_id, int player_id) {
        System.out.println("GameServiceServant: Player " + player_id + " attempting to leave game: " + game_id);

        try {
            playerService.leaveGameInternal(game_id, player_id);
            System.out.println("Player " + player_id + " successfully left game " + game_id);
            return true;
        } catch (Exception e) {
            System.err.println("Error when player " + player_id + " tried to leave game " + game_id + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
}
