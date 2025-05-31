package player.controller;

import application.WhatsTheWordApplication;
import common.model.game.GameModel;
import common.model.player.PlayerModel;
import common.services.game.GameService;
import common.services.player.PlayerService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/* TODO
    - Icon loading for multiple players joining a lobby, and working UI timer countdown update
 */
public class PlayerLobbyController {

    private WhatsTheWordApplication application;
    private PlayerModel currentPlayer;
    private PlayerService playerService;
    private GameService gameService;
    private int currentGameID = -1;

    private final int MAX_PLAYERS_IN_LOBBY = 5;
    private final List<PlayerModel> playersInLobbyList = new ArrayList<>();

    @FXML private Text lobbyStatusText;
    @FXML private Text lobbyTimer;
    @FXML private Text playerCountText;
    @FXML private ImageView naviImageOne;
    @FXML private ImageView naviImageTwo;
    @FXML private ImageView naviImageThree;
    @FXML private ImageView naviImageFour;
    @FXML private ImageView naviImageFive;
    @FXML private Button readyButton; // Not required for now because of autoplay when two players have joined
    @FXML private Button backButton;

    private List<ImageView> playerSlotImages;

    private Timeline clientLobbyTimer;
    private AtomicInteger remainingLobbyTimeSeconds;
    private int LOBBY_MAX_WAIT_TIME_SECONDS = 10; // default; can be configured by admin to server

    public void initData(WhatsTheWordApplication app, PlayerModel player, PlayerService playerService, GameService gameService, int lobbyWaitingTimeSeconds) {
        this.application = app;
        this.currentPlayer = player;
        this.playerService = playerService;
        this.gameService = gameService;
        this.LOBBY_MAX_WAIT_TIME_SECONDS = lobbyWaitingTimeSeconds;
    }

    public void setLobbyGameID(int gameID) {
        this.currentGameID = gameID;
        System.out.println("Currently in lobby (Game ID: " + gameID + ")");

        if (currentPlayer != null && !isPlayerInLocalList(currentPlayer.player_id)) {
            playersInLobbyList.add(currentPlayer);
        }

        updateLobbyDisplay();

        startClientLobbyTimer(LOBBY_MAX_WAIT_TIME_SECONDS);
    }

    public void initialize() {
        playerSlotImages = Arrays.asList(naviImageOne, naviImageTwo, naviImageThree, naviImageFour, naviImageFive);

        if (backButton != null) {
            backButton.setOnAction(event -> handleBackButtonAction());
        }

        if (lobbyStatusText != null) {
            lobbyStatusText.setText("Connecting to lobby...");
        }

        if (lobbyTimer != null) {
            lobbyTimer.setText(LOBBY_MAX_WAIT_TIME_SECONDS + "s"); // initial display
        }

        if (playerCountText != null) {
            playerCountText.setText("0/" + MAX_PLAYERS_IN_LOBBY);
        }

        updatePlayerSlotsUI();
    }

    private void startClientLobbyTimer(int totalSeconds) {
        stopClientLobbyTimer();

        remainingLobbyTimeSeconds = new AtomicInteger(totalSeconds);
        updateLobbyTimerDisplay(remainingLobbyTimeSeconds.get());

        clientLobbyTimer = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            int remaining = remainingLobbyTimeSeconds.decrementAndGet();
            updateLobbyTimerDisplay(remaining);

            if (remaining < 0) {
                stopClientLobbyTimer();

                if (lobbyStatusText != null && playersInLobbyList.size() < 2) {
                    lobbyStatusText.setText("Waiting for server...");
                }
            }
        }));
        clientLobbyTimer.setCycleCount(Timeline.INDEFINITE);

        clientLobbyTimer.play();
    }

    private void stopClientLobbyTimer() {
        if (clientLobbyTimer != null) {
            clientLobbyTimer.stop();
            clientLobbyTimer = null;
        }
    }

    public void updateLobbyTimerDisplay(int remainingSeconds) {
        Platform.runLater(() -> {
            if (lobbyTimer != null) {
                lobbyTimer.setText(String.format("%ds", Math.max(0, remainingSeconds))); // Ensure non-negative
            }
        });
    }

    public void handleBackButtonAction() {
        stopClientLobbyTimer();

        if (lobbyStatusText != null) {
            lobbyStatusText.setText("Leaving lobby...");
        }

        Platform.runLater(() -> {
            if (this.currentGameID > 0) {
                try {
                    gameService.leaveGame(this.currentGameID, this.currentPlayer.player_id);
                    System.out.println("\nSuccessfully left lobby (Game ID: " + this.currentGameID + ")");
                } catch (Exception e) {
                    System.err.println("Error leaving game: " + this.currentGameID);
                    e.printStackTrace();
                }
            }

            Stage currentStage = (Stage) backButton.getScene().getWindow();

            if (this.application != null && this.currentPlayer != null) {
                try {
                    this.application.showPlayerHomepage(this.currentPlayer, currentStage);
                } catch (Exception e) {
                    System.err.println("Exception in showPlayerHomepage: " + e.getMessage());
                    e.printStackTrace();
                }
            } else {
                System.err.println("Cannot navigate - application or currentPlayer is null!");
            }
        });
    }

    private void updateLobbyDisplay() {
        Platform.runLater(() -> {
            if (lobbyStatusText != null && currentPlayer != null) {
                if (playersInLobbyList.size() < 2 && currentGameID > 0) {
                    lobbyStatusText.setText("Waiting for opponent for Game " + currentGameID + "...");
                } else if (playersInLobbyList.size() >= 2 && currentGameID > 0) {
                    lobbyStatusText.setText("Lobby full! Game " + currentGameID + " preparing to start...");
                } else {
                    lobbyStatusText.setText("Welcome, " + currentPlayer.username + "!");
                }
            }

            if (playerCountText != null) {
                playerCountText.setText(playersInLobbyList.size() + "/" + 5);
            }

            updatePlayerSlotsUI();
        });
    }

    // TODO Fix and implement when other players join the lobby
    private void updatePlayerSlotsUI() {
        Platform.runLater(() -> {
            Image activePlayerImage = new Image(Objects.requireNonNull(getClass().getResourceAsStream("/assets/naviHead.png")));
            Image inactivePlayerImage = new Image(Objects.requireNonNull(getClass().getResourceAsStream("/assets/naviHeadGrey.png")));

            naviImageOne.setImage(inactivePlayerImage);
            naviImageTwo.setImage(inactivePlayerImage);
            naviImageThree.setImage(inactivePlayerImage);
            naviImageFour.setImage(inactivePlayerImage);
            naviImageFive.setImage(inactivePlayerImage);

            int players = playersInLobbyList.size();
            switch (players){
                case 1 : naviImageOne.setImage(activePlayerImage);
                    playerCountText.setText("1/5");
                    break;
                case 2:
                    naviImageOne.setImage(activePlayerImage);
                    naviImageTwo.setImage(activePlayerImage);
                    playerCountText.setText("2/5");
                    break;
                case 3:
                    naviImageOne.setImage(activePlayerImage);
                    naviImageTwo.setImage(activePlayerImage);
                    naviImageThree.setImage(activePlayerImage);
                    playerCountText.setText("3/5");
                    break;
                case 4:
                    naviImageOne.setImage(activePlayerImage);
                    naviImageTwo.setImage(activePlayerImage);
                    naviImageThree.setImage(activePlayerImage);
                    naviImageFour.setImage(activePlayerImage);
                    playerCountText.setText("4/5");
                    break;
                case 5:
                    naviImageOne.setImage(activePlayerImage);
                    naviImageTwo.setImage(activePlayerImage);
                    naviImageThree.setImage(activePlayerImage);
                    naviImageFour.setImage(activePlayerImage);
                    naviImageFive.setImage(activePlayerImage);
                    playerCountText.setText("5/5");
                    break;
                default:
                    System.out.println("Null player count, can't update icons");
            }
        });
    }

    public void processLobbyTimeout(String errorMessage) {
        stopClientLobbyTimer();

        Platform.runLater(() -> {
            System.out.println("Lobby timeout processing: " + errorMessage);

            if (lobbyStatusText != null) {
                lobbyStatusText.setText("Lobby timed out. No opponent joined.");
            }

            // TODO Transfer this to a method
            javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION);
            alert.setTitle("Lobby Timeout");
            alert.setHeaderText(errorMessage);
            alert.setContentText("You will be now returned to the homepage.");

            alert.showAndWait();

            if (lobbyTimer != null) {
                lobbyTimer.setText("Lobby timeout!");
            }

            Stage currentStage = null;
            if (backButton != null && backButton.getScene() != null) {
                currentStage = (Stage) backButton.getScene().getWindow();
            } else if (lobbyStatusText != null && lobbyStatusText.getScene() != null) {
                currentStage = (Stage) lobbyStatusText.getScene().getWindow();
            }

            if (this.application != null && this.currentPlayer != null) {
                try {
                    this.application.showPlayerHomepage(this.currentPlayer, currentStage);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
    }

    private boolean isPlayerInLocalList(int playerId) {
        return playersInLobbyList.stream().anyMatch(p -> p.player_id == playerId);
    }

    public void displayPlayerJoined(PlayerModel joinedPlayer) {
        // TODO: Implement UI when another player joins the lobby
    }

    public void displayPlayerLeft(PlayerModel leftPlayer) {
        // TODO: Implement UI update when player leaves lobby
    }

    public void displayGameStarting(GameModel gameDetails) {
        // TODO: Implement UI changes when game is starting (wag muna agad agad siguro)
    }

    public void updateLobbyTimer(int remainingTime) {
        // TODO: Time configuration UI implementation
    }
}

