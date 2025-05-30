package player.controller;

import application.WhatsTheWordApplication;
import common.exceptions.GameLobbyTimeoutException;
import common.model.player.Player;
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
    @FXML private ImageView settingButton;

    @FXML private Label usernameHomeLabel;
    @FXML private Label helloLabel; // Added from FXML

    // Services and data
    private WhatsTheWordApplication application;
    private PlayerService playerService;
    private GameService gameService;
    private GameCallback gameCallback;
    private Player currentPlayer;

    private DropShadow dropShadow = new DropShadow(5, 2, 2, Color.web("#3D0BB2"));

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

    public void initData(WhatsTheWordApplication application, Player player) {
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
                Node rankingContent = FXMLLoader.load(Objects.requireNonNull(getClass().getResource("/fxml/player/PlayerRanking.fxml")));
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

        // Settings Button
        setupButtonAnimation(settingButton);
        settingButton.setOnMouseClicked(event -> {
            try {
                // TODO Go to admin login if the the client is currently a player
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
            int gameID = -1;

            try {
                gameID = playerService.joinOrCreateGame(currentPlayer.player_id);
            } catch (GameLobbyTimeoutException e) {
                System.err.println("GameLobbyTimeoutException: " + e.message);
                return;
            } catch (Exception e) {
                System.err.println("Unexpected error: " + e.getMessage());
                e.printStackTrace();
                return;
            }

            if (gameID > 0) {
                System.out.println("Successfully joined/created a game lobby. (Game ID: " + gameID + ")");

                try {
                    FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(getClass().getResource("/fxml/player/PlayerLobby.fxml")));
                    Node gameContent = loader.load();

                    PlayerLobbyController lobbyController = loader.getController();

                    lobbyController.initData(this.application, this.currentPlayer, this.playerService, this.gameService);
                    lobbyController.setLobbyGameID(gameID);

                    if (mainPane != null) {
                        mainPane.getChildren().clear();
                        mainPane.getChildren().add(gameContent);
                    } else {
                        System.err.println("mainPane is null. Cannot display lobby.");
                    }
                } catch (IOException e) {
                    System.err.print("Failed to load PlayerLobby.fxml: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                System.err.println("Join or Create Game call failed.");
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