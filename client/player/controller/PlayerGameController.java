package player.controller;

import application.WhatsTheWordApplication;
import common.exceptions.InvalidInputException;
import common.model.game.GameModel;
import common.model.game.GameRound;
import common.model.player.PlayerModel;
import common.services.game.GameService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;


public class PlayerGameController {

    /* TODO notes
            - right GIF on correct letter input
            - wrong GIF on wrong letter input
            - add popup on game win
     */
    @FXML private ImageView characterImageView; // just the balloon
    @FXML private StackPane stackpane;
    @FXML private Button exitButton;

    // PATHS
    private static final String DEFAULT_CHARACTER_GIF = "/assets/gifs/defaultGIF.gif";
    private static final String END_GIF = "/assets/gifs/endGIF.gif";
    private static final String RIGHT_ANSWER_GIF = "/assets/gifs/rightGIF.gif";
    private static final String WRONG_ANSWER_GIF = "/assets/gifs/wrongGIF.gif";

    private Timeline timeline;

    // Data
    private WhatsTheWordApplication application;
    private PlayerModel currentPlayer;
    private GameModel currentGameDetails;
    private GameService gameService;
    private int currentWordLength;

    private List<LetterController> letterControllerList = new ArrayList<>();


    //letter buttons
    @FXML
    private Button a_button, b_button, c_button, d_button, e_button,
            f_button, g_button, h_button, i_button, j_button,
            k_button, l_button, m_button, n_button, o_button,
            p_button, q_button, r_button, s_button, t_button,
            u_button, v_button, w_button, x_button, y_button,
            z_button;
    @FXML
    private GridPane letterBoxGrid;

    @FXML
    private GridPane lifeGrid;

    //timer
    @FXML
    private Text gameTimerText;
    private Timeline gameTimer;
    private int secondsRemaining;
    private int roundDuration;

    //Main Vbox
    @FXML private VBox leftVBox;
    @FXML private VBox rightVBox;
    @FXML private HBox primaryHbox;

    public void initData(WhatsTheWordApplication app, PlayerModel player, GameModel gameDetails, GameService gameService) {
        this.application = app;
        this.currentPlayer = player;
        this.currentGameDetails = gameDetails;
        this.gameService = gameService;
        app.getGameCallbackImpl().setPlayerGameController(this);
    }

    public void initialize() {
        setDefaultCharacterGif();
        setClipping();
        //testGIFPlayback();

        if (exitButton != null) {
            exitButton.setOnAction(event -> handleExitGameAction());
        }
    }

    public void setCurrentWordLength(int currentWordLength) {
        this.currentWordLength = currentWordLength;
    }

    public void setSecondsRemaining(int secondsRemaining) {
        this.secondsRemaining = secondsRemaining;
    }

    public void setRoundDuration(int roundDuration) {
        this.roundDuration = roundDuration;
    }

    public void setLetterBox(int wordLength) {
        setCurrentWordLength(wordLength);

        letterBoxGrid.getChildren().clear(); // Clear existing boxes
        letterBoxGrid.getColumnConstraints().clear(); // Optional: reset constraints

        try {
            for (int i = 0; i < currentWordLength; i++) {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/LetterBox.fxml"));
                AnchorPane letterPane = loader.load();

                LetterController letterController = loader.getController();
                letterController.setLetter(' ');

                letterControllerList.add(letterController);
                // Add to grid
                letterBoxGrid.add(letterPane, i, 0);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        if (currentGameDetails != null) {
            this.secondsRemaining = currentGameDetails.gameRoundDuration;
            System.out.println("[TIMER] Starting round timer with " + this.secondsRemaining + " seconds from server settings.");

            startGameTimer();
        } else {
            System.err.println("[TIMER ERROR] Cannot start timer, currentGameDetails is null!");
        }
    }
    private void setDefaultCharacterGif() {
        setCharacterImage(DEFAULT_CHARACTER_GIF); // IDLE
    }

    private void setClipping() { // rounded clipping for GIF side
        Rectangle clip = new Rectangle();
        clip.setWidth(251.0);
        clip.setHeight(424.0);
        clip.setArcWidth(20.0);
        clip.setArcHeight(20.0);
        stackpane.setClip(clip);
    }

    public void setCharacterImage(String imagePath) {
        try {
            Image characterImage = new Image(getClass().getResourceAsStream(imagePath));
            characterImageView.setImage(characterImage);
        } catch (Exception e) {
            System.err.println("Failed to load: " + imagePath);
            e.printStackTrace();
        }
    }

    private void showTemporaryImage(String imagePath, double displayDuration) {
        if (timeline != null) {
            timeline.stop();
        }
        setCharacterImage(imagePath);
        /* it would be better if there was no displayDuration passed because
           it's all the same, but it's there anyway in case of the need to handle longer GIFs
        */
        timeline = new Timeline(new KeyFrame(
                Duration.seconds(displayDuration), e -> setCharacterIdle() // for continuous idle
        ));
        timeline.play();
    }

    public void setCharacterIdle() {
        setCharacterImage(DEFAULT_CHARACTER_GIF);
    }

    public void playRightAnswerGIF() {
        showTemporaryImage(RIGHT_ANSWER_GIF, 2);
    }
    public void playWrongAnswerGIF() {
        showTemporaryImage(WRONG_ANSWER_GIF, 2);
    }
    public void playEndGIF() {
        showTemporaryImage(END_GIF, 2);

    }

    public void stopCurrentAnimation() { // if you need to stop
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
        // setCharacterImage(DEFAULT_CHARACTER_GIF);
    }

    private void handleExitGameAction() {
        if (this.application == null || this.currentPlayer == null || this.currentGameDetails == null || this.gameService == null) {
            System.err.println("Game controller is not properly initialized... Exit failed");

            Alert errorAlert = new Alert(Alert.AlertType.ERROR);
            errorAlert.setTitle("Application Error");
            errorAlert.setHeaderText("Cannot Exit Game");
            errorAlert.setContentText("A critical error occurred. Unable to process game exit functionality.");
            errorAlert.showAndWait();
            return;
        }

        Alert confirmationDialog = new Alert(Alert.AlertType.CONFIRMATION);
        confirmationDialog.setTitle("Confirm Exit");
        confirmationDialog.setHeaderText("Leave Current Game");
        confirmationDialog.setContentText("Are you sure you want to leave the game and return to the homepage?");

        Optional<ButtonType> result = confirmationDialog.showAndWait();

        if (result.isPresent() && result.get() == ButtonType.OK) {
            System.out.println("Player " + currentPlayer.username + " confirmed to leave game ID: " + currentGameDetails.game_id);

            stopCurrentAnimation();

            try {
                System.out.println("Notifying server: player " + currentPlayer.player_id + " leaving game " + currentGameDetails.game_id);
                gameService.leaveGame(currentGameDetails.game_id, currentPlayer.player_id);
                System.out.println("Successfully notified server about leaving game.");
            } catch (Exception e) {
                System.err.println("Error calling gameService.leaveGame(): " + e.getMessage());
                e.printStackTrace();
            }

            Stage currentStage = (Stage) exitButton.getScene().getWindow();
            application.showPlayerHomepage(currentPlayer, currentStage);
        } else {
            System.out.println("Player " + currentPlayer.username + " cancelled leaving the game.");
        }
    }

    public Button getExitButton() { return exitButton; }

    private void decreaseLife() {
        Platform.runLater(() -> {
            int currentLives = lifeGrid.getChildren().size();

            if (currentLives > 0) {
                lifeGrid.getChildren().remove(currentLives - 1);
            }

            if (currentLives - 1 == 0) {
                disableAllLetterButtons();
            }
        });
    }


    private void disableAllLetterButtons() {
        // Disable all letter buttons
        a_button.setDisable(true);
        b_button.setDisable(true);
        c_button.setDisable(true);
        d_button.setDisable(true);
        e_button.setDisable(true);
        f_button.setDisable(true);
        g_button.setDisable(true);
        h_button.setDisable(true);
        i_button.setDisable(true);
        j_button.setDisable(true);
        k_button.setDisable(true);
        l_button.setDisable(true);
        m_button.setDisable(true);
        n_button.setDisable(true);
        o_button.setDisable(true);
        p_button.setDisable(true);
        q_button.setDisable(true);
        r_button.setDisable(true);
        s_button.setDisable(true);
        t_button.setDisable(true);
        u_button.setDisable(true);
        v_button.setDisable(true);
        w_button.setDisable(true);
        x_button.setDisable(true);
        y_button.setDisable(true);
        z_button.setDisable(true);
    }

    //timer method
    private void startGameTimer() {
        if (gameTimer != null) {
            gameTimer.stop();
        }

        gameTimerText.setText(String.valueOf(secondsRemaining));

        gameTimer = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            secondsRemaining--;
            gameTimerText.setText(String.valueOf(secondsRemaining));

            if (secondsRemaining <= 0) {
                gameTimer.stop();
                disableAllLetterButtons();
                playEndGIF();
                notifyRoundEndToServer();
            }
        }));

        gameTimer.setCycleCount(Timeline.INDEFINITE);
        gameTimer.play();
    }

    private boolean isWordFullyGuessed() {
        for (LetterController controller : letterControllerList) {
            if (Objects.equals(controller.getLetter(), " ")) {
                return false;
            }
        }
        return true;
    }


    //handles letter button clicks
    @FXML
    void onLetterButtonClick(ActionEvent event) {
        Button clickedButton = (Button) event.getSource();
        String text = clickedButton.getText();

        if (text != null && text.length() == 1) {
            onLetterGuess(text, clickedButton);
        }
    }

    private void onLetterGuess(String letter,Button clickedButton){
        try {
            gameService.makeGuess(currentGameDetails.game_id, currentPlayer.player_id, letter);
        } catch (InvalidInputException e) {
            throw new RuntimeException(e);
        }
    }


    //for confirming correct letters
    public void confirmLetter(String letter, boolean isCorrect, String currentWordState) {
        letter = letter.toUpperCase();
        boolean matchFound = false;

        // Reveal letter in the word display
        for (int i = 0; i < currentWordState.length(); i++) {
            if (Character.toUpperCase(currentWordState.charAt(i)) == letter.charAt(0)) {
                matchFound = true;
                letterControllerList.get(i).setLetter(letter.charAt(0)); // Show letter in UI
            }
        }

        // Get the button
        Button clickedButton = getLetterButton(letter.charAt(0));
        if (clickedButton == null) {
            System.err.println("No button found for letter: " + letter);
            return;
        }

        clickedButton.setDisable(true);

        if (matchFound || isCorrect) {
            clickedButton.setStyle("-fx-background-color: #6aaa64; -fx-text-fill: white;"); // Green
            playRightAnswerGIF();
        } else {
            clickedButton.setStyle("-fx-background-color: #d33f49; -fx-text-fill: white;"); // Red
            decreaseLife();
            playWrongAnswerGIF();
        }

        if (isWordFullyGuessed()) {
            disableAllLetterButtons();
            playEndGIF();
            gameTimer.stop();
            notifyWinToServer();
        }
    }

    //returns the button clicked
    private Button getLetterButton(char letter) {
        switch (Character.toUpperCase(letter)) {
            case 'A': return a_button;
            case 'B': return b_button;
            case 'C': return c_button;
            case 'D': return d_button;
            case 'E': return e_button;
            case 'F': return f_button;
            case 'G': return g_button;
            case 'H': return h_button;
            case 'I': return i_button;
            case 'J': return j_button;
            case 'K': return k_button;
            case 'L': return l_button;
            case 'M': return m_button;
            case 'N': return n_button;
            case 'O': return o_button;
            case 'P': return p_button;
            case 'Q': return q_button;
            case 'R': return r_button;
            case 'S': return s_button;
            case 'T': return t_button;
            case 'U': return u_button;
            case 'V': return v_button;
            case 'W': return w_button;
            case 'X': return x_button;
            case 'Y': return y_button;
            case 'Z': return z_button;
            default: return null;
        }
    }



    //sets the round details
    public void setRoundDetails(){

    }

    public void showLoadScreen(GameRound roundDetails, String roundWinner, GameModel gameModel) {
        gameTimer.stop(); // ensures that timer stops
        this.currentGameDetails = gameModel;
        int nxtRound = gameModel.roundsPlayed.length - 1;
        setRoundDetails(gameModel.roundsPlayed[nxtRound], gameModel.gameRoundDuration);
        // Use Platform.runLater to ensure this code runs on the JavaFX Application Thread
        Platform.runLater(() -> {
            try {
                // Load the load screen FXML
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/GameRoundLoadScreen.fxml"));
                Parent loadScreen = loader.load();
                String roundCount = String.valueOf(roundDetails.roundNumber);
                GameRoundLoadScreenController controller = loader.getController();
                controller.setWordTV(roundDetails.wordToGuess);
                controller.setRoundCountTV(roundCount); // Use the calculated roundCount
                controller.setRoundWinner(roundWinner);
                controller.startCountdown();
                controller.setGameController(this);
                // Clear the VBox and insert the load screen
                rightVBox.getChildren().clear();
                rightVBox.getChildren().add(loadScreen);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
        try {
            showScoreBoard(gameModel);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public void showScoreBoard(GameModel gameModel) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/GameScoreBoard.fxml"));
        Parent loadScreen = loader.load();
        GameScoreBoardController controller = loader.getController();

//        ArrayList<PlayerModel> players = gameModel.players.
//        controller.setPlayerModel();

        // Clear the VBox and insert the load screen
        leftVBox.getChildren().clear();
        leftVBox.getChildren().add(loadScreen);

    }

    public void setRoundDetails(GameRound gameRound, int roundDuration){
        setCurrentWordLength(gameRound.wordToGuess.length());
        setRoundDuration(roundDuration);
    }

    //call after count down in round loading screen is finished
    public void nextRound() {
        Scene scene = primaryHbox.getScene();
        if (scene == null) {
            System.err.println("Scene is null. Cannot retrieve the Stage.");
            return;
        }

        Stage currentStage = (Stage) scene.getWindow();
        if (currentStage == null) {
            System.err.println("Current stage is null.");
            return; // Handle the error appropriately
        }

        refreshWholeUI(currentStage);
    }


    public void refreshWholeUI(Stage stage) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/PlayerGame.fxml"));
            Parent root = loader.load();

            PlayerGameController newController = loader.getController();

            newController.initData(application, currentPlayer, currentGameDetails, gameService);

            int newWordLength = currentGameDetails.roundsPlayed[currentGameDetails.currentRoundNumber - 1].wordToGuess.length();
            newController.setSecondsRemaining(roundDuration);
            newController.setLetterBox(newWordLength);

            stage.setScene(new Scene(root));
            stage.getScene().getStylesheets().add(getClass().getResource("/styles/Player.css").toExternalForm());
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void notifyWinToServer(){
        gameService.notifyRoundWin(currentGameDetails.game_id, currentPlayer.player_id);
    }

    private void notifyRoundEndToServer(){
        gameService.notifyRoundEnd(currentGameDetails.game_id, currentGameDetails.currentRoundNumber);
    }



    // TEST
    /*
    public void testGIFPlayback() {
        playRightAnswerGIF();
        //playWrongAnswerGIF();
        //playEndGIF();

    }
    */
}