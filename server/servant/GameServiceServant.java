package servant;

import common.exceptions.InvalidInputException;
import common.model.game.GuessResult;
import common.services.game.GameServicePOA;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class GameServiceServant extends GameServicePOA {

    private PlayerServiceServant playerService;

    public GameServiceServant(PlayerServiceServant playerService) {
        this.playerService = playerService;
    }

    @Override
    public GuessResult makeGuess(int game_id, int player_id, String letterGuess) throws InvalidInputException {
        return playerService.onLetterGuess(game_id,player_id,letterGuess);
    }

    @Override
    public boolean leaveGame(int game_id, int player_id) {
        System.out.println("\n[LEAVE GAME] Player " + player_id + " attempting to leave game/lobby");

        try {
            playerService.leaveGameInternal(game_id, player_id);
            System.out.println("[LEAVE GAME] Player " + player_id + " successfully left the game.");
            return true;
        } catch (Exception e) {
            System.err.println("[LEAVE GAME] Error when player " + player_id + " tried to leave game " + game_id + ": " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public void notifyRoundEnd(int game_id, int round) {
        playerService.onRoundEnd(game_id, round);
    }

    @Override
    public void notifyRoundWin(int game_id, int player_id) {
        playerService.onRoundWin(game_id, player_id);
    }

    @Override
    public void notifyRoundStart(int game_id, int player_id) {

    }
}
