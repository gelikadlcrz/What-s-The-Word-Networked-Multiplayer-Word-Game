package player.controller;

import admin.controller.AdminHomepageController;
import admin.controller.AdminLogInController;
import application.WhatsTheWordApplication;
import common.exceptions.IsLoggedInException;
import common.model.player.PlayerModel;
import common.services.game.GameCallback;
import common.services.player.PlayerService;
import javafx.application.Platform;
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

        final Stage currentLoginStage = (Stage) loginButton.getScene().getWindow();

        if (currentLoginStage == null) {
            System.err.println("Could not get login stage. Aborting login.");
            Platform.runLater(() -> {
                errorLabel.setText("UI Error. Please restart.");
                loginButton.setDisable(false);
            });
            return;
        }

        loginButton.setDisable(true);

        new Thread(() -> {
            try {
                PlayerModel player = playerService.login(username, password, gameCallback);
                System.out.println("\nPlayer " + username + " has logged in.");

                Platform.runLater(() -> {
                    loginButton.setDisable(false);

                    if (player != null && player.player_id > 0) {
                        loadHomepage(player, currentLoginStage);
                    } else {
                        errorLabel.setText("Invalid username or password.");
                    }
                });

            } catch (IsLoggedInException ilie) {
                System.err.println("IsLoggedInException: " + ilie.message);
                Platform.runLater(() -> {
                    loginButton.setDisable(false);
                    errorLabel.setText("Login Failed: " + ilie.message);
                    ilie.printStackTrace();
                });
            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    loginButton.setDisable(false);
                    handleLoginError(e);
                });
            }
        }).start();
    }

    @FXML
    private void navigateToAdminLogin() {
        try {
            Stage currentStage = (Stage) toAdminLoginButton.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminLogIn.fxml"));
            Parent root = loader.load();
            AdminLogInController controller = loader.getController();
            controller.setApplication(this.application);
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

    private void loadHomepage(PlayerModel player, Stage stageToClose) {
        if (application == null) { // null check for application instance
            System.err.println("Application is null. Cannot load homepage.");
            handleLoginError(new IllegalStateException("Application context instance not set."));
            return;
        }

        if (player == null) { // null check for player instance
            System.err.println("Player data is null. Cannot load homepage.");
            handleLoginError(new IllegalStateException("Player data missing after login."));
            return;
        }

        try {
            Platform.runLater(() -> {
                try {
                    application.showPlayerHomepage(player, stageToClose);
                } catch (Exception e) {
                    System.err.println("Error transitioning to homepage...");
                    e.printStackTrace();
                    handleLoginError(e);
                }
            });
        } catch (Exception e) {
            System.err.println("Error transitioning to homepage...");
            e.printStackTrace();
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