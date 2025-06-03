package player.controller;

import application.WhatsTheWordApplication;
import common.model.game.GameModel;
import common.model.player.PlayerModel;
import common.services.game.GameService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Border;
import javafx.scene.layout.BorderStroke;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;


public class PlayerGameController {

    /* TODO notes
            - right GIF on correct letter input
            - wrong GIF on wrong letter input
            - add popup on game win
     */
    @FXML
    private ImageView characterImageView; // just the balloon
    @FXML
    private StackPane stackpane;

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

    public void initData(WhatsTheWordApplication app, PlayerModel player, GameModel gameDetails, GameService gameService) {
        this.application = app;
        this.currentPlayer = player;
        this.currentGameDetails = gameDetails;
        this.gameService = gameService;
    }

    public void initialize() {
        setDefaultCharacterGif();
        setClipping();
        //testGIFPlayback();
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
        showTemporaryImage(RIGHT_ANSWER_GIF, 1);
    }
    public void playWrongAnswerGIF() {
        showTemporaryImage(WRONG_ANSWER_GIF, 1);
    }
    public void playEndGIF() {
        showTemporaryImage(END_GIF, 1);

    }

    public void stopCurrentAnimation() { // if you need to stop
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
        // setCharacterImage(DEFAULT_CHARACTER_GIF);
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