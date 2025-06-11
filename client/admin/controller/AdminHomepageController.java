package admin.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;

import java.io.IOException;
public class AdminHomepageController {
    @FXML
    Button createPlayerButton;
    @FXML
    Button gameDurationButton;
    @FXML
    Button viewAllPlayersButton;
    @FXML
    Button lobbyTimeButton;
    @FXML
    AnchorPane mainPane;

    public void initialize(){
        viewAllPlayersButton.setOnAction(actionEvent -> {
            try {
                Parent table = FXMLLoader.load(getClass().getResource("/fxml/admin/AdminPlayerTable.fxml"));
                mainPane.getChildren().setAll(table);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    @FXML
    public void handleCreatePlayer(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminCreatePlayer.fxml"));
        Parent root = loader.load();

        Stage stage = new Stage();
        stage.setScene(new Scene(root));
        stage.setTitle("Admin Create Player");
        stage.show();
    }
    @FXML
    public void handleEditGameDuration(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminEditGameDuration.fxml"));
        Parent root = loader.load();

        Stage stage = new Stage();
        stage.setScene(new Scene(root));
        stage.setTitle("Edit Game Duration");
        stage.show();

    }
    @FXML
    public void handleEditLobbyTime(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminEditWaitingTime.fxml"));
        Parent root = loader.load();

        Stage stage = new Stage();
        stage.setScene(new Scene(root));
        stage.setTitle("Edit Lobby Waiting Time");
        stage.show();
    }
}
