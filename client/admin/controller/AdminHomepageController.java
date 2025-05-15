package admin.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.AnchorPane;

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
}
