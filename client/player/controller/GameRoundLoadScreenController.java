package player.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.text.Text;
import javafx.util.Duration;

public class GameRoundLoadScreenController {

    @FXML
    private Text countDownTV;

    private Timeline countTimer;
    private int secondsRemaining = 10;

    @FXML
    private Text roundCountTV;

    @FXML
    private Text wordTV;


    @FXML
    private Text roundWinner;

    private PlayerGameController gameController;

    public void setRoundWinner(String roundWinner) {
        this.roundWinner.setText(roundWinner);
    }
    public void setGameController(PlayerGameController gameController) {
        this.gameController = gameController;
    }

    public void setRoundCountTV(String roundCount) {
        this.roundCountTV.setText(roundCount + "/10");
    }

    public void setWordTV(String word) {
        this.wordTV.setText(word);
    }

    public void startCountdown() {
        secondsRemaining = 10; // reset each time
        countDownTV.setText("Next round starts in " + String.valueOf(secondsRemaining) +"s...");

        countTimer = new Timeline(
                new KeyFrame(Duration.seconds(1), e -> {
                    secondsRemaining--;
                    countDownTV.setText("Next round starts in " + String.valueOf(secondsRemaining) +"s...");

                    if (secondsRemaining <= 0) {
                        countTimer.stop();
                        gameController.nextRound();
                        if (gameController != null) {
//                            gameController.onCountdownFinished(); // notify game controller
                        }
                    }
                })
        );
        countTimer.setCycleCount(secondsRemaining);
        countTimer.play();
    }

    public void stopCountdown() {
        if (countTimer != null) {
            countTimer.stop();
        }
    }
}
