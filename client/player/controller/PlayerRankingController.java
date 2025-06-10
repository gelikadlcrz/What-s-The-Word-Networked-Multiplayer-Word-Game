package player.controller;

import common.model.player.PlayerModel;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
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

public class PlayerRankingController {

    @FXML private ImageView backButton;
    @FXML private TableView<PlayerRankingWrapper> rankingsTable;
    @FXML private javafx.scene.control.TableColumn<PlayerRankingWrapper, Integer> rankColumn;
    @FXML private javafx.scene.control.TableColumn<PlayerRankingWrapper, String> usernameColumn;
    @FXML private TableColumn<PlayerRankingWrapper, Integer> winsColumn;

    PlayerServiceServant servant;

    private Timeline refreshTimeline;

    public PlayerRankingController() {
        this.servant = new PlayerServiceServant();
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

                        Node homepageContent = FXMLLoader.load(getClass().getResource("/fxml/player/PlayerRanking.fxml"));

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
        PlayerModel[] playerRankings = servant.getLeaderboard(5);

        ObservableList<PlayerRankingWrapper> rankingWrapperList = FXCollections.observableArrayList();

        if (playerRankings != null) {
            for (PlayerModel playerRanking : playerRankings) {
                rankingWrapperList.add(new PlayerRankingWrapper(playerRanking));
            }
        }

        rankingsTable.setItems(rankingWrapperList);
    }
}