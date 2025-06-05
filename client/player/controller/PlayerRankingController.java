package player.controller;

import common.model.player.PlayerModel;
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
import servant.PlayerServiceServant;

import java.io.IOException;

public class PlayerRankingController {

    @FXML private ImageView backButton;
    @FXML private TableView<PlayerRankingWrapper> rankingsTable;
    @FXML private javafx.scene.control.TableColumn<PlayerRankingWrapper, Integer> rankColumn;
    @FXML private javafx.scene.control.TableColumn<PlayerRankingWrapper, String> usernameColumn;
    @FXML private TableColumn<PlayerRankingWrapper, Integer> winsColumn;

    private PlayerModel[] playerRankings;
    PlayerServiceServant servant;

    public void initialize() {
        playerRankings = servant.getLeaderboard(5);

        ObservableList<PlayerRankingWrapper> rankingWrapperList = FXCollections.observableArrayList();

        if (playerRankings != null) {
            for (PlayerModel playerRanking : playerRankings) {
                rankingWrapperList.add(new PlayerRankingWrapper(playerRanking));
            }
        }

        rankColumn.setCellValueFactory(new PropertyValueFactory<>("rank"));
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        winsColumn.setCellValueFactory(new PropertyValueFactory<>("wins"));

        // Set the data to the TableView
        rankingsTable.setItems(rankingWrapperList);

        if (backButton != null) {
            backButton.setOnMouseClicked(event -> {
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
}