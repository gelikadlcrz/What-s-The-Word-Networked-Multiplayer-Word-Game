package player.controller;

import application.WhatsTheWordApplication;
import common.exceptions.GameLobbyTimeoutException;
import common.model.player.PlayerModel;
import common.services.game.GameCallback;
import common.services.game.GameService;
import common.services.player.PlayerService;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.Objects;

// TODO: Add logout button to go back to PlayerLogIn view
public class PlayerHomepageController {

    @FXML private ImageView profileImageView;
    @FXML private Circle circleProfile;
    @FXML private AnchorPane mainPane;
    @FXML private AnchorPane root;

    @FXML private ImageView joinGameButton;
    @FXML private ImageView topUsersButton;
    @FXML private ImageView profileButton;
    @FXML private ImageView exitButton;

    @FXML private Label usernameHomeLabel;
    @FXML private Label helloLabel; // Added from FXML

    // Services and data
    private WhatsTheWordApplication application;
    private PlayerService playerService;
    private GameService gameService;
    private GameCallback gameCallback;
    private PlayerModel currentPlayer;

    private DropShadow dropShadow = new DropShadow(5, 2, 2, Color.web("#3D0BB2"));

    public void setCurrentPlayer(PlayerModel currentPlayer) {
        this.currentPlayer = currentPlayer;
    }

    // TODO cleanup
    @FXML
    public void initialize() {
        try {
            dropShadow.setRadius(0);
            setupButtons();
        } catch (Exception e) {
            System.err.println("CRITICAL ERROR in PlayerHomepageController.initialize(): " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void initData(WhatsTheWordApplication application, PlayerModel player) {
        try {
            if (application == null || player == null) {
                throw new IllegalArgumentException("Application and player cannot be null");
            }

            this.application = application;
            this.playerService = application.getPlayerService();
            this.gameService = application.getGameService();
            this.gameCallback = application.getGameCallback();
            this.currentPlayer = player;

            updateUI();

            System.out.println("Initializing data for Player " + player.username + "...");
        } catch (Exception e) {
            System.err.println("Error in initializing data at PlayerHomepageController");
            e.printStackTrace();
        }
    }

    // TODO When coming from a different view (not directly from login -> player homepage,
    //  usernameHomeLabel doesn't get updated (ex. Homepage -> Leaderboard -> Back to Homepage)
    private void updateUI() {
        if (usernameHomeLabel != null) {
            usernameHomeLabel.setText(currentPlayer.username);
        } else {
            System.err.println("Username is null.");
        }

        helloLabel.setFont(Font.loadFont("Borel", 18));
    }

    private void setupButtons() {

        // Join Game button
        setupButtonAnimation(joinGameButton);
        joinGameButton.setOnMouseClicked(event -> handleJoinGameButton());

        // Top Users button
        setupButtonAnimation(topUsersButton);
        topUsersButton.setOnMouseClicked(event -> {
            try {
                FXMLLoader loader = new FXMLLoader();
                loader.setLocation(Objects.requireNonNull(getClass().getResource("/fxml/player/PlayerRanking.fxml")));
                Node rankingContent = loader.load();

                PlayerRankingController prController = loader.getController();
                prController.setCurrentPlayer(currentPlayer);

                mainPane.getChildren().clear();
                mainPane.getChildren().add(rankingContent);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });

        // Profile Button
        setupButtonAnimation(profileButton);
        profileButton.setOnMouseClicked(event -> {
            try {
                Node profileContent = FXMLLoader.load(getClass().getResource("/fxml/player/PlayerProfile.fxml"));
                mainPane.getChildren().clear();
                mainPane.getChildren().add(profileContent);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });

        // TODO Logout button here
        setupButtonAnimation(exitButton);
        exitButton.setOnMouseClicked(event -> {
            try {
                // TODO Go to login page not admin homepage
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminHomepage.fxml"));
                Parent root = loader.load();
                Stage stage = new Stage();
                stage.setScene(new Scene(root));
                stage.setTitle("Player Settings");
                stage.show();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    /**
     * When this button is pressed, either:
     *  a. Join a game lobby
     *  b. Create a new game lobby (if no game lobbies are found)
     */
    private void handleJoinGameButton() {
        System.out.println("\nPlayer " + currentPlayer.player_id + " joining/creating a game...");

        Platform.runLater(() -> {
            try {
                if (application == null || application.getPlayerService() == null) {
                    System.err.println("Application or PlayerService is not initialized in PlayerHomepageController!");

                    return;
                }
                if (currentPlayer == null) {
                    System.err.println("CurrentPlayer is not initialized in PlayerHomepageController!");
                    return;
                }

                // get time config
                int lobbyWaitTimeSeconds = application.getPlayerService().getLobbyWaitTimeConfiguration();
                System.out.println("Fetched lobbyWaitTimeSeconds from server: " + lobbyWaitTimeSeconds);

                // join game
                int gameID = application.getPlayerService().joinOrCreateGame(currentPlayer.player_id);
                System.out.println("Server returned gameID: " + gameID);

                if (gameID > 0) {
                    System.out.println("Successfully joined/created game lobby (Game ID: " + gameID + "). Transitioning to lobby screen...");
                    application.showPlayerLobby(gameID, lobbyWaitTimeSeconds);
                } else {
                    System.err.println("Failed to join or create game. Server returned gameID: " + gameID);
                }

            } catch (GameLobbyTimeoutException e) {
                System.err.println("GameLobbyTimeoutException from server: " + e.message);
            } catch (Exception e) {
                System.err.println("Unexpected error during join/create game process: " + e.getMessage());
                e.printStackTrace();
            }
        });
    }

    private void setupButtonAnimation(ImageView button) {

        TranslateTransition hoverTransition = new TranslateTransition(Duration.millis(100), button);
        hoverTransition.setToY(-1);
        hoverTransition.setToX(-1);

        TranslateTransition exitTransition = new TranslateTransition(Duration.millis(50), button);
        exitTransition.setToY(0);
        exitTransition.setToX(0);

        button.setOnMouseEntered(event -> {
            button.setEffect(dropShadow);
            button.setCursor(Cursor.HAND);
            hoverTransition.play();
        });

        button.setOnMouseExited(event -> {
            button.setEffect(null);
            exitTransition.play();
        });
    }
}