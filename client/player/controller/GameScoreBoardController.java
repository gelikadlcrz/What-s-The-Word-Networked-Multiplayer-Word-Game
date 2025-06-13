package player.controller;

import common.model.player.PlayerModel;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.AnchorPane;

import java.util.ArrayList;

public class GameScoreBoardController {

    @FXML
    private AnchorPane scoreGrid;

    @FXML
    private TableView<PlayerModel> tableScoreBoard;

    ArrayList<PlayerModel> playerModel;

    public void setPlayerModel(ArrayList<PlayerModel> playerModel) {
        this.playerModel = playerModel;
        initializeTableView();
    }

    public void initializeTableView() {
        TableColumn<PlayerModel, String> usernameCol = new TableColumn<>("Username");
        usernameCol.setCellValueFactory(new PropertyValueFactory<>("username"));

        TableColumn<PlayerModel, Integer> winCountCol = new TableColumn<>("Wins");
        winCountCol.setCellValueFactory(new PropertyValueFactory<>("totalWinCount"));

        tableScoreBoard.getColumns().setAll(usernameCol, winCountCol);

        ObservableList<PlayerModel> observableList = FXCollections.observableArrayList(playerModel);
        tableScoreBoard.setItems(observableList);
    }
}
