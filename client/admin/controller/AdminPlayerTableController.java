package admin.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.layout.AnchorPane;

import java.io.IOException;

public class AdminPlayerTableController {

    @FXML
    Button backButton;
    @FXML
    Button editButton;
    @FXML
    Button deleteButton;
    @FXML
    TableView allPlayersTable;
    @FXML
    AnchorPane mainPane;

    public void initialize(){
        backButton.setOnAction(actionEvent -> {
            try {
                Parent back = FXMLLoader.load(getClass().getResource("/fxml/admin/AdminHomepage.fxml"));
                mainPane.getChildren().setAll(back);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });

    }
}



