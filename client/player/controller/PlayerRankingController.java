package player.controller;

import common.model.player.PlayerModel;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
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

    PlayerServiceServant servant;
    private Timeline refreshTimeline;
    private PlayerModel currentPlayer;

    public PlayerRankingController() {
        this.servant = new PlayerServiceServant();
    }

    public void setCurrentPlayer(PlayerModel currentPlayer) {
        this.currentPlayer = currentPlayer;
    }

    public void initialize() {
        rankColumn.setCellValueFactory(new PropertyValueFactory<>("rank"));
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        winsColumn.setCellValueFactory(new PropertyValueFactory<>("wins"));

        refreshTable();

        refreshTimeline = new Timeline(new KeyFrame(Duration.seconds(30), event -> {
            refreshTable();
        }));
        refreshTimeline.setCycleCount(Timeline.INDEFINITE);
        refreshTimeline.play();

        if (backButton != null) {
            backButton.setOnMouseClicked(event -> {
                if (refreshTimeline != null) {
                    refreshTimeline.stop();
                    // System.out.println("Player Ranking refresh timeline stopped."); uncomment for debugging
                }

                try {
                    AnchorPane parentPane = (AnchorPane) backButton.getScene().lookup("#mainPane");

                    if (parentPane != null) {

                        FXMLLoader loader = new FXMLLoader();
                        loader.setLocation(Objects.requireNonNull(getClass().getResource("/fxml/player/PlayerHomepage.fxml")));
                        Node homepageContent = loader.load();

                        PlayerHomepageController phController = loader.getController();
                        phController.setCurrentPlayer(currentPlayer);

                        parentPane.getChildren().clear();
                        parentPane.getChildren().add(homepageContent);

                        AnchorPane.setTopAnchor(homepageContent, 0.0);
                        AnchorPane.setRightAnchor(homepageContent, 0.0);
                        AnchorPane.setBottomAnchor(homepageContent, 0.0);
                        AnchorPane.setLeftAnchor(homepageContent, 0.0);
                    } else {
                        System.err.println("Could not find mainPane in the scene");
                    }
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
        }
    }

    private void refreshTable() {
        PlayerModel[] rawPlayers = servant.getLeaderboard(5);

        if (rawPlayers != null && rawPlayers.length > 0) {
           List<RankedPlayerDisplay> rankedPlayers = processPlayerRankings(rawPlayers);
           rankingsTable.setItems(FXCollections.observableArrayList(rankedPlayers));
        } else {
            rankingsTable.setItems(FXCollections.emptyObservableList());
            System.out.println("No player data received from servant or list is empty.");
        }
    }

    private List<RankedPlayerDisplay> processPlayerRankings(PlayerModel[] players) {
        List<PlayerModel> playerList = new ArrayList<>(Arrays.asList(players));

        playerList.sort((p1, p2) -> Integer.compare(p2.totalWinCount, p1.totalWinCount));

        List<RankedPlayerDisplay> rankedDisplayList = new ArrayList<>();
        int currentRank = 1;
        int lastWins = -1;

        for (int i = 0; i < playerList.size(); i++) {
            PlayerModel currentPlayerModel = playerList.get(i);

            if (i == 0 || currentPlayerModel.totalWinCount < lastWins) {

                currentRank = i + 1;
                lastWins = currentPlayerModel.totalWinCount;
            }

            rankedDisplayList.add(new RankedPlayerDisplay(currentPlayerModel, currentRank));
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