package player.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.AnchorPane;

import java.io.IOException;

public class PlayerLobbyController {
    @FXML
    Button backButton;

    public void initialize(){
        try {
            handleBackButton();
        }catch (Exception e) {
            e.printStackTrace();
        }
    }
    public void handleBackButton() {
        backButton.setOnAction(event -> {
            try {
                AnchorPane parentPane = (AnchorPane) backButton.getScene().lookup("#mainPane");

                if (parentPane != null) {

                    Node homepageContent = FXMLLoader.load(getClass().getResource("/fxml/player/PlayerHomepage.fxml"));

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

