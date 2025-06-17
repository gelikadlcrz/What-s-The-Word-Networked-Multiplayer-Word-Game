package admin.controller;

import application.WhatsTheWordApplication;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;
import servant.AdminServiceServant;
import common.exceptions.AuthenticationFailedException;
import common.model.admin.AdminModel;

import java.io.IOException;
import java.util.Objects;

public class AdminLogInController {

    public TextField usernameField;
    public PasswordField passwordField;
    public Button loginButton;
    @FXML public ImageView backButton;
    private AdminServiceServant adminServiceServant = new AdminServiceServant();
    private WhatsTheWordApplication application;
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
    public void setApplication(WhatsTheWordApplication application){
        this.application = application;
    }

    public void handleLogin(ActionEvent actionEvent) {
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();

        // Validate input
        if (username.isEmpty() || password.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Login Failed", "Please enter both username and password");
            return;
        }

        try {
            // Attempt login
            AdminModel admin = adminServiceServant.login(username, password);

            System.out.println("yay login successful " + username + " " + password);
            // Login successful - open admin homepage
            openAdminHomepage(actionEvent, admin);
            System.out.println("^o^ homepage suksesfuley opened");
        } catch (AuthenticationFailedException e) {
            showAlert(Alert.AlertType.ERROR, "Login Failed", "Invalid username or password");
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Login Error", "An error occurred during login");
        }
    }

    private void openAdminHomepage(ActionEvent event, AdminModel admin) {
        try {
            // Close current window
            Stage currentStage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            currentStage.close();

            // Load admin homepage
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminHomepage.fxml"));
            Parent root = loader.load();
            AdminHomepageController controller = loader.getController();
            controller.setApplication(this.application);

//            //Pass admin data to homepage controller, not sure yet if needed, maybe for logging?
//            AdminHomepageController homepageController = loader.getController();
//            homepageController.setAdmin(admin);

            // Create new stage
            Stage homepageStage = new Stage();
            Scene scene = new Scene(root);

            // Set stage properties
            homepageStage.setScene(scene);
            homepageStage.setTitle("What's The Word? - Admin Homepage");
            homepageStage.show();

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Navigation Error", "Could not open admin homepage");
        }
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}