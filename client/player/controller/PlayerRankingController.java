package player.controller;

import application.WhatsTheWordApplication;
import common.model.player.PlayerModel;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.util.Duration;
import servant.PlayerServiceServant;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

// TODO initialize player data/instance when going back to homepage
public class PlayerRankingController {

    @FXML private ImageView backButton;
    @FXML private TableView<RankedPlayerDisplay> rankingsTable;
    @FXML private javafx.scene.control.TableColumn<RankedPlayerDisplay, Integer> rankColumn;
    @FXML private javafx.scene.control.TableColumn<RankedPlayerDisplay, String> usernameColumn;
    @FXML private TableColumn<RankedPlayerDisplay, Integer> winsColumn;

    private WhatsTheWordApplication application;
    private PlayerHomepageController parentController;

    private Timeline refreshTimeline;

    public PlayerRankingController() {
    }

    public void initData(WhatsTheWordApplication app, PlayerHomepageController parent) {
        this.application = app;
        this.parentController = parent;
    }

    public void initialize() {
        rankColumn.setCellValueFactory(new PropertyValueFactory<>("rank"));
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        winsColumn.setCellValueFactory(new PropertyValueFactory<>("wins"));

        if (backButton != null) {
            backButton.setOnMouseClicked(event -> {
                if (refreshTimeline != null) {
                    refreshTimeline.stop();
                }

                if (parentController != null) {
                    parentController.showMainContent();
                }
            });
        }

        // delay before first table refresh for setApplication
        new Timeline(new KeyFrame(Duration.millis(50), event -> {
            refreshTable();

            refreshTimeline = new Timeline(new KeyFrame(Duration.seconds(30), e -> refreshTable()));
            refreshTimeline.setCycleCount(Timeline.INDEFINITE);
            refreshTimeline.play();
        })).play();
    }

    private void refreshTable() {
        if (application == null || application.getPlayerService() == null) {
            System.err.println("Cannot refresh leaderboard: Application or PlayerService is not available.");
            return;
        }

        new Thread(() -> {
            PlayerModel[] rawPlayers = application.getPlayerService().getLeaderboard(5);
            List<RankedPlayerDisplay> rankedPlayers = processPlayerRankings(rawPlayers);

            Platform.runLater(() -> {
                if (rankedPlayers != null && !rankedPlayers.isEmpty()) {
                    rankingsTable.setItems(FXCollections.observableArrayList(rankedPlayers));
                } else {
                    rankingsTable.setItems(FXCollections.emptyObservableList());
                    System.out.println("No player data received from server or list is empty.");
                }
            });
        }).start();
    }

    private List<RankedPlayerDisplay> processPlayerRankings(PlayerModel[] players) {
        if (players == null) {
            return new ArrayList<>();
        }

        List<PlayerModel> playerList = new ArrayList<>(Arrays.asList(players));

        playerList.sort((p1, p2) -> Integer.compare(p2.totalWinCount, p1.totalWinCount));

        List<RankedPlayerDisplay> rankedDisplayList = new ArrayList<>();

        int rankingLimit = Math.min(playerList.size(), 5);
        for (int i = 0; i < rankingLimit; i++) {
            rankedDisplayList.add(new RankedPlayerDisplay(playerList.get(i), i + 1));
        }
        return rankedDisplayList;
    }

    public static class RankedPlayerDisplay {
        private final PlayerModel player;
        private final int rank;

        public RankedPlayerDisplay(PlayerModel player, int rank) {
            this.player = player;
            this.rank = rank;
        }

        public int getRank() {
            return rank;
        }

        public String getUsername() {
            return player.username;
        }

        public int getWins() {
            return player.totalWinCount;
        }
    }
}