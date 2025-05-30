package player.controller;

import application.WhatsTheWordApplication;
import common.model.game.Game;
import common.model.player.Player;
import common.services.game.GameService;
import common.services.player.PlayerService;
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

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class PlayerLobbyController {

    private WhatsTheWordApplication application;
    private Player currentPlayer;
    private PlayerService playerService;
    private GameService gameService;
    private int currentGameID = -1;

    private final int MAX_PLAYERS_IN_LOBBY = 5;
    private final List<Player> playersInLobbyList = new ArrayList<>();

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

    public void initData(WhatsTheWordApplication app, Player player, PlayerService playerService, GameService gameService) {
        this.application = app;
        this.currentPlayer = player;
        this.playerService = playerService;
        this.gameService = gameService;

        if (this.application == null || this.currentPlayer == null || this.playerService == null || this.gameService == null) {
            System.err.println("Received null for required objects.");
        }
    }

    public void setLobbyGameID(int gameID) {
        this.currentGameID = gameID;
        System.out.println("Currently in lobby (Game ID: " + gameID + ")");

        if (currentPlayer != null && !isPlayerInLocalList(currentPlayer.player_id)) {
            playersInLobbyList.add(currentPlayer);
        }

        updateLobbyDisplay();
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
            lobbyTimer.setText("--s");
        }

        if (playerCountText != null) {
            playerCountText.setText("0/" + MAX_PLAYERS_IN_LOBBY);
        }

        updatePlayerSlotsUI();
    }

    public void handleBackButtonAction() {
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

            for (int i = 0; i < playerSlotImages.size(); i++) {
                if (i < playersInLobbyList.size()) {
                    playerSlotImages.get(i).setImage(activePlayerImage);
                } else {
                    playerSlotImages.get(i).setImage(inactivePlayerImage);
                }
            }
        });
    }

    private boolean isPlayerInLocalList(int playerId) {
        return playersInLobbyList.stream().anyMatch(p -> p.player_id == playerId);
    }

    public void displayPlayerJoined(Player joinedPlayer) {
        // TODO: Implement UI when another player joins the lobby
    }

    public void displayPlayerLeft(Player leftPlayer) {
        // TODO: Implement UI update when player leaves lobby
    }

    public void displayGameStarting(Game gameDetails) {
        // TODO: Implement UI changes when game is starting (wag muna agad agad siguro)
    }

    public void updateLobbyTimer(int remainingTime) {
        // TODO: Time configuration UI implementation
    }
}

