package callback;

import common.model.game.Game;
import common.model.game.GuessResult;
import common.model.player.Player;
import common.services.game.GameCallbackPOA;

public class GameCallbackImpl extends GameCallbackPOA {

    @Override
    public void onGameStart(Game game) {

    }

    @Override
    public void onGameEnd(Game game, Player winner) {

    }

    @Override
    public void onPlayerJoined(Player player) {

    }

    @Override
    public void onPlayerLeft(Player player) {

    }

    @Override
    public void onPlayerGuess(GuessResult guessResult) {

    }

    @Override
    public void onTimerUpdate(int remainingTime) {

    }

    @Override
    public void onRoundStart(int roundNumber, int gameDuration) {

    }

    @Override
    public void onHintReveal(String hint) {

    }

    @Override
    public void onGuessResult(GuessResult result, String currentWordState) {

    }
}
