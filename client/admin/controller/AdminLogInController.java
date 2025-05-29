package admin.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Objects;

public class AdminLogInController {

    public TextField usernameField;
    public PasswordField passwordField;
    public Button loginButton;
    @FXML public ImageView backButton;

    @FXML
    public void initialize() {
        if (backButton != null) {
            backButton.setOnMouseClicked(event -> {
                try {
                    Stage currentStage = (Stage) ((Node) event.getSource()).getScene().getWindow();

                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/PlayerLogIn.fxml"));
                    Parent root = loader.load();

                    Stage playerLoginStage = new Stage();
                    Scene scene = new Scene(root);

                    scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/styles/Player.css")).toExternalForm());

                    playerLoginStage.setScene(scene);
                    playerLoginStage.setTitle("What's The Word? - Player Login");
                    playerLoginStage.setResizable(false);
                    playerLoginStage.setMinWidth(900);
                    playerLoginStage.setMinHeight(600);
                    playerLoginStage.show();

                    currentStage.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
        }
    }

    public void handleLogin(ActionEvent actionEvent) {
    }
}
