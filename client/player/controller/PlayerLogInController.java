package player.controller;

import application.WhatsTheWordApplication;
import common.model.player.Player;
import common.services.game.GameCallback;
import common.services.player.PlayerService;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.omg.CORBA.COMM_FAILURE;
import org.omg.CORBA.TRANSIENT;

import java.io.IOException;
import java.util.Objects;

// TODO Change text fields and login button to image
public class PlayerLogInController {

    public Text toAdminLoginButton;
    public Button loginButton;
    public TextField usernameField;
    public PasswordField passwordField;
    @FXML public Text errorLabel;

    private WhatsTheWordApplication application;
    private PlayerService playerService;
    private GameCallback gameCallback;

    @FXML
    public void initialize() {
        toAdminLoginButton.setOnMouseClicked(event -> navigateToAdminLogin());
    }

    public void setApplication(WhatsTheWordApplication application) {
        this.application = application;
        this.playerService = application.getPlayerService();
        this.gameCallback = application.getGameCallback();
    }

    @FXML
    private void handleLogin(ActionEvent event) {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter both username and password");
            return;
        }

        try {
            Player player = playerService.login(username, password, gameCallback);

            if (player != null) {
                loadHomepage(player);
            } else {
                errorLabel.setText("Invalid username or password");
            }

            System.out.println("Player " + username + " has logged in.");
        } catch (Exception e) {
            handleLoginError(e);
        }
    }

    @FXML
    private void navigateToAdminLogin() {
        try {
            Stage currentStage = (Stage) toAdminLoginButton.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminLogIn.fxml"));
            Parent root = loader.load();

            Stage stage = new Stage();
            Scene scene = new Scene(root);
            scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/styles/Admin.css")).toExternalForm()); // using player css for background
            stage.setScene(scene);
            stage.setTitle("What's The Word? - Admin Login");
            stage.setResizable(false);
            stage.setMinWidth(900);
            stage.setMinHeight(600);
            stage.show();

            currentStage.close();
        } catch (IOException e) {
            errorLabel.setText("Failed to load admin login page");
        }
    }

    private void loadHomepage(Player player) {
        try {
            Stage currentStage = (Stage) loginButton.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/PlayerHomepage.fxml"));
            Parent root = loader.load();

            PlayerHomepageController controller = loader.getController();
            controller.initData(application, player);

            Stage stage = new Stage();
            Scene scene = new Scene(root);
            scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/styles/Player.css")).toExternalForm());
            stage.setScene(scene);
            stage.setTitle("What's The Word? - " + player.username);
            stage.setResizable(false);
            stage.setMinWidth(900);
            stage.setMinHeight(600);
            stage.show();

            currentStage.close();
        } catch (IOException e) {
            handleLoginError(e);
        }
    }

    // TODO Create alert box for errors
    private void handleLoginError(Exception e) {
        String errorMessage;
        if (e instanceof COMM_FAILURE) {
            errorMessage = "Connection to server lost";
        } else if (e instanceof TRANSIENT) {
            errorMessage = "Server temporarily unavailable";
        } else {
            errorMessage = "Login error: " + e.getMessage();
        }

        errorLabel.setText(errorMessage);
    }
}