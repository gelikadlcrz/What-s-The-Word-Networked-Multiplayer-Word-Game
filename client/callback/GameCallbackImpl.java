package callback;

import application.WhatsTheWordApplication;
import common.model.game.GameModel;
import common.model.game.GameRound;
import common.model.game.GuessResult;
import common.model.player.PlayerModel;
import common.services.game.GameCallbackPOA;
import javafx.application.Platform;
import player.controller.PlayerGameController;

import java.util.Arrays;

public class GameCallbackImpl extends GameCallbackPOA {

    private WhatsTheWordApplication mainApplication;
    private PlayerGameController gameController;

    public GameCallbackImpl(WhatsTheWordApplication app) {
        this.mainApplication = app;
    }

    public void setPlayerGameController(PlayerGameController gameController){
        this.gameController = gameController;
    }

    @Override
    public void onGameStart(GameModel game) {
        System.out.println("[CALLBACK] onGameStart received. Players: " + Arrays.toString(game.player_ids));

        Platform.runLater(() -> {
            if (mainApplication != null) {
                mainApplication.showPlayerGameScreen(game);
            } else {
                System.err.println("mainApplication is null. (onGameStart)");
            }
        });
    }

    @Override
    public void onGameEnd(GameModel game, PlayerModel winner) {
        System.out.println("[CALLBACK] onGameEnd received. (Game ID: " + game.game_id + ") \nWINNER: " + (winner != null ? winner.username : "No winner (or draw)"));

        Platform.runLater(() -> {
            if (mainApplication != null) {
                mainApplication.handleGameEnd(game, winner);
            } else {
                System.err.println("mainApplication is null. (onGameEnd)");
            }
        });
    }

    @Override
    public void onRoundStart(int roundNumber, int gameDuration) {

    }

    @Override
    public void onRoundEnd(GameRound roundDetails, GameModel roundWinnerDetails) {
        // Get the current round (just ended)
        int lastRoundNumber = (int) roundWinnerDetails.roundsPlayed.length - 2;
        GameRound lastRound = roundWinnerDetails.roundsPlayed[lastRoundNumber];

        long winnerId = lastRound.roundWinner_id;
        String winnerUserName = "No winner";

        // Find winner's username from the gameModel.players list
//        for (PlayerModel player : roundWinnerDetails.players) {
//            if (player.player_id == winnerId) {
//                winnerUserName = player.username;
//                break;
//            }
//        }

        if(winnerId != 0) winnerUserName = String.valueOf(winnerId);


        gameController.showLoadScreen(lastRound, winnerUserName, roundWinnerDetails);
    }

    @Override
    public void onPlayerJoined(PlayerModel player) {
        System.out.println("[CALLBACK] onPlayerJoined received: " + player.username);

        Platform.runLater(() -> {
            if (mainApplication != null) {
                mainApplication.handlePlayerJoinedLobby(player);
            } else {
                System.err.println("mainApplication is null. (onPlayerJoined)");
            }
        });
    }

    @Override
    public void onPlayerLeft(PlayerModel player) {
        System.out.println("[CALLBACK] onPlayerLeft received: " + player.username);

        Platform.runLater(() -> {
            if (mainApplication != null) {
                mainApplication.handlePlayerLeftLobby(player);
            } else {
                System.out.println("mainApplication is null. (onPlayerLeft)");
            }
        });
    }

    @Override
    public void onPlayerGuess(GuessResult guessResult) {

    }

    @Override
    public void onHintReveal(String hint) {

    }

    @Override
    public void onGuessResult(GuessResult result, String currentWordState) {
        String letter = result.guess;
        boolean isCorrect = result.isCorrect;

        gameController.confirmLetter(letter, isCorrect, currentWordState);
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

        if (errorMessage != null &&
                errorMessage.startsWith("Lobby for game ") &&
                errorMessage.endsWith(" timed out. Not enough players joined.")) {
            Platform.runLater(() -> {
                if (mainApplication != null) {
                    mainApplication.handleLobbyTimeout(errorMessage);
                } else {
                    System.err.println("mainApplication is null.");
                }
            });
        } else {
            // TODO Add other onError conditions here
            System.err.println("[CALLBACK] Unhandled onError: " + errorMessage);
        }
    }
}
