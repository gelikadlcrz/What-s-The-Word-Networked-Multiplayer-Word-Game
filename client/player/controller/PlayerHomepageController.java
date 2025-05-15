package player.controller;

import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;

public class PlayerHomepageController {

    @FXML private ImageView profileImageView;
    @FXML private Circle circleProfile;
    @FXML private AnchorPane mainPane;
    @FXML private AnchorPane root;

    @FXML private ImageView joinGameButton;
    @FXML private ImageView topUsersButton;
    @FXML private ImageView profileButton;
    @FXML private ImageView settingButton;

    @FXML private Label usernameHomeLabel;

    private DropShadow dropShadow = new DropShadow(5, 2, 2, Color.web("#3D0BB2"));

    public void initialize() {
        dropShadow.setRadius(0);
        setupButtons();
    }

    private void setupButtons() {
        // Join Game button
        setupButtonAnimation(joinGameButton);

        // Top 5 Users button
        setupButtonAnimation(topUsersButton);
        topUsersButton.setOnMouseClicked(event -> {
            try {
                Node rankingContent = FXMLLoader.load(getClass().getResource("/fxml/player/PlayerRanking.fxml"));
                mainPane.getChildren().clear();
                mainPane.getChildren().add(rankingContent);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });

        //PROFILE Button
        setupButtonAnimation(profileButton);
        profileButton.setOnMouseClicked(event -> {
            try {
                Node rankingContent = FXMLLoader.load(getClass().getResource("/fxml/player/PlayerProfile.fxml"));
                mainPane.getChildren().clear();
                mainPane.getChildren().add(rankingContent);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });

        setupButtonAnimation(settingButton);
        settingButton.setOnMouseClicked(event -> {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminHomepage.fxml"));
                Scene scene = new Scene(loader.load());
                Stage newStage = new Stage();
                newStage.setTitle("Admin Dashboard");
                newStage.setScene(scene);
                newStage.show();
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    private void setupButtonAnimation(ImageView button) {
        if (button == null) return;

        TranslateTransition hoverTransition = new TranslateTransition(Duration.millis(100), button);
        hoverTransition.setToY(-1);
        hoverTransition.setToX(-1);

        TranslateTransition exitTransition = new TranslateTransition(Duration.millis(50), button);
        exitTransition.setToY(0);
        exitTransition.setToX(0);

        button.setOnMouseEntered(event -> {
            button.setEffect(dropShadow);
            button.setCursor(Cursor.HAND);
            hoverTransition.play();
        });

        button.setOnMouseExited(event -> {
            button.setEffect(null);
            exitTransition.play();
        });
    }
}