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
    - Hide 10s timer for subsequent players and only show to game creator
 */
public class PlayerLobbyController {

    private WhatsTheWordApplication application;
    private PlayerModel currentPlayer;
    private PlayerService playerService;
    private GameService gameService;
    private int currentGameID = -1;

    private boolean showInitialCountdown = false; // only show to game lobby creator, not to subsequent players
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

        // add this player to list
        if (currentPlayer != null && !isPlayerInLocalList(currentPlayer.player_id)) {
            playersInLobbyList.add(currentPlayer);
        }

        // hidden timer condition
        if (playersInLobbyList.size() == 1 && playersInLobbyList.get(0).player_id == currentPlayer.player_id) {
            showInitialCountdown = true;
        } else {
            showInitialCountdown = false;
        }

        updateLobbyDisplay();

        startClientLobbyTimer(LOBBY_MAX_WAIT_TIME_SECONDS);
    }

    public void addPlayerToView(PlayerModel joinedPlayer) {
        if (joinedPlayer == null) {
            System.err.println("addPlayerToView error: null player.");
            return;
        }

        // verify adding current player if already in the list
        if (isPlayerInLocalList(joinedPlayer.player_id)) {
            updateLobbyDisplay();
            return;
        }

        playersInLobbyList.add(joinedPlayer);
        System.out.println(joinedPlayer.username + " has been added to local lobby list via callback. Player Count: " + playersInLobbyList.size());

        if (showInitialCountdown && playersInLobbyList.size() >= 2) {
            showInitialCountdown = false;
            stopClientLobbyTimer();
            if (lobbyTimer != null) {
                lobbyTimer.setVisible(false);
            }
        }

        updateLobbyDisplay();
    }

    public void removePlayerFromView(PlayerModel leftPlayer) {
        if (leftPlayer == null) {
            System.err.println("removePlayerFromView = null player.");
            return;
        }

        if (currentPlayer != null && leftPlayer.player_id == currentPlayer.player_id) {
            System.out.println("Current player " + leftPlayer.username + " has left the lobby.");
            return;
        }

        boolean removed = playersInLobbyList.removeIf(p -> p.player_id == leftPlayer.player_id);
        if (removed) {
            System.out.println(leftPlayer.username + " has been removed from local lobby list via callback. Player count: " + playersInLobbyList.size());
            updateLobbyDisplay();
        }
    }

    public void initialize() {
        playerSlotImages = Arrays.asList(naviImageOne, naviImageTwo, naviImageThree, naviImageFour, naviImageFive);

        if (backButton != null) {
            backButton.setOnAction(event -> handleBackButtonAction());
        }

        if (lobbyTimer != null) {
            lobbyTimer.setVisible(false);
            lobbyTimer.setText(LOBBY_MAX_WAIT_TIME_SECONDS + "s"); // initial display
        }

        if (lobbyStatusText != null) {
            lobbyStatusText.setText("Connecting to lobby...");
        }

        if (playerCountText != null) {
            playerCountText.setText("0/" + MAX_PLAYERS_IN_LOBBY);
        }

        updatePlayerSlotsUI();
    }

    private void startClientLobbyTimer(int totalSeconds) {
        stopClientLobbyTimer();

        // hide timer
        if (!showInitialCountdown) {
            if (lobbyTimer != null) {
                lobbyTimer.setVisible(false);
            }

            return;
        }

        // show timer
        if (lobbyTimer != null) {
            lobbyTimer.setVisible(true); // show timer
            lobbyTimer.setText(totalSeconds + "s");
        }

        remainingLobbyTimeSeconds = new AtomicInteger(totalSeconds);
        updateLobbyTimerDisplay(remainingLobbyTimeSeconds.get());

        clientLobbyTimer = new Timeline(new KeyFrame(Duration.seconds(1), event -> {
            if (!showInitialCountdown) {
                stopClientLobbyTimer();
                return;
            }

            int remaining = remainingLobbyTimeSeconds.decrementAndGet();
            updateLobbyTimerDisplay(remaining);

            if (remaining <= 0) {
                stopClientLobbyTimer();
                System.out.println("Lobby timer countdown finished.");

                if (lobbyStatusText != null && playersInLobbyList.size() < 2) {
                    lobbyStatusText.setText("Waiting for server...");
                }
            }
        }));

        clientLobbyTimer.setCycleCount(totalSeconds);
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
            if (lobbyTimer != null && lobbyTimer.isVisible()) {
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
            int currentPlayersInList = playersInLobbyList.size();

            if (playerCountText != null) {
                playerCountText.setText(currentPlayersInList + "/" + MAX_PLAYERS_IN_LOBBY);
            }

            if (lobbyStatusText != null) {
                if (currentGameID > 0) {
                    if (showInitialCountdown && currentPlayersInList == 1 && currentPlayer != null && playersInLobbyList.get(0).player_id == currentPlayer.player_id) {
                        lobbyStatusText.setText("Waiting for an opponent for Game " + currentGameID + "...");
                    } else if (currentPlayersInList >= 2 && currentPlayersInList < MAX_PLAYERS_IN_LOBBY) {
                        lobbyStatusText.setText("Waiting for more players for Game " + currentGameID + "...");
                    } else if (currentPlayersInList >= 5) {
                        lobbyStatusText.setText("Lobby full! Game " + currentGameID + " preparing to start...");
                    } else if (currentPlayersInList == 1 && currentPlayer != null && playersInLobbyList.get(0).player_id == currentPlayer.player_id && !showInitialCountdown) {
                        lobbyStatusText.setText("Waiting for an opponent for Game " + currentGameID + "...");
                    } else if (currentPlayersInList == 0 && currentPlayer != null) {
                        lobbyStatusText.setText("Leaving lobby...");
                    } else {
                        lobbyStatusText.setText("Please wait...");
                    }
                } else if (currentPlayer != null) {
                    lobbyStatusText.setText("Welcome, " + currentPlayer.username + "!");
                } else {
                    lobbyStatusText.setText("Connecting...");
                }
            }

            updatePlayerSlotsUI();
        });
    }

    private void updatePlayerSlotsUI() {
        Platform.runLater(() -> {
            Image activePlayerImage = new Image(Objects.requireNonNull(getClass().getResourceAsStream("/assets/naviHead.png")));
            Image inactivePlayerImage = new Image(Objects.requireNonNull(getClass().getResourceAsStream("/assets/naviHeadGrey.png")));

            for (int i = 0; i < playerSlotImages.size(); i++) {
                if (i < playersInLobbyList.size()) {
                    playerSlotImages.get(i).setImage(activePlayerImage);
                } else {
                    playerSlotImages.get(i).setImage(inactivePlayerImage);
                }
            }
        });
    }

    public void processLobbyTimeout(String errorMessage) {
        showInitialCountdown = false;
        stopClientLobbyTimer();

        Platform.runLater(() -> {
            if (lobbyStatusText != null) {
                lobbyStatusText.setText("Lobby timed out. No opponent joined.");
            }

            if (lobbyTimer != null) {
                lobbyTimer.setText("Timeout!");
                lobbyTimer.setVisible(true);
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

