package callback;

import application.WhatsTheWordApplication;
import common.model.game.Game;
import common.model.game.GameRound;
import common.model.game.GuessResult;
import common.model.player.Player;
import common.services.game.GameCallbackPOA;
import javafx.application.Platform;

import java.util.Arrays;

public class GameCallbackImpl extends GameCallbackPOA {

    private WhatsTheWordApplication mainApplication;

    public GameCallbackImpl(WhatsTheWordApplication app) {
        this.mainApplication = app;
    }

    @Override
    public void onGameStart(Game game) {

    }

    @Override
    public void onGameEnd(Game game, Player winner) {

    }

    @Override
    public void onRoundStart(int roundNumber, int gameDuration) {

    }

    @Override
    public void onRoundEnd(GameRound roundDetails, Player roundWinnerDetails) {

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
    public void onHintReveal(String hint) {

    }

    @Override
    public void onGuessResult(GuessResult result, String currentWordState) {

    }

    @Override
    public void onGameLobbyTimerUpdate(int remainingTime) {

    }

    @Override
    public void onRoundTimerUpdate(int remainingTime) {

    }

    @Override
    public void onError(String errorMessage) {
        System.out.println("\n[CALLBACK] onError callback received: " + errorMessage);

        if (errorMessage != null && errorMessage.startsWith("Lobby for game ") && errorMessage.endsWith(" timed out.")) {
            Platform.runLater(() -> {
                if (mainApplication != null) {
                    mainApplication.handleLobbyTimeout(errorMessage);
                } else {
                    System.err.println("mainApplication is null.");
                }
            });
        } else {
            // TODO Add other onError conditions here
        }
    }
}
