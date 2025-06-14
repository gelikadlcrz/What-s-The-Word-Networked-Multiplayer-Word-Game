package admin.controller;

import common.exceptions.InvalidInputException;
import common.model.player.PlayerModel;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import servant.AdminServiceServant;

public class AdminEditPlayerController {
    private PlayerModel player;
    @FXML private TextField usernameTextField;
    @FXML private TextField passwordTextField;
    @FXML private Button doneButton;
    private final AdminServiceServant adminServiceServant = new AdminServiceServant();

    private DropShadow dropShadow = new DropShadow(5, 2, 2, Color.web("#3D0BB2"));

    public void initialize(){
        dropShadow.setRadius(0);
        doneButton.setEffect(dropShadow);
    }

    public void setPlayerData(PlayerModel player) {
        this.player = player;
        // Set prompt text with current values
        usernameTextField.setPromptText("Current: " + player.username);
        passwordTextField.setPromptText("Current: " + player.password );
    }

    @FXML
    public void handleEditPlayer(ActionEvent event){
        String newUsername = usernameTextField.getText().trim();
        String newPassword = passwordTextField.getText().trim();

        // Determine what to update
        boolean updateUsername = !newUsername.isEmpty();
        boolean updatePassword = !newPassword.isEmpty();

        // If no changes requested
        if (!updateUsername && !updatePassword) {
            showAlert(Alert.AlertType.INFORMATION, "No Changes",
                    "No changes were made to player details");
            return;
        }

        // Use current values if fields are empty
        String finalUsername = updateUsername ? newUsername : player.username;
        String finalPassword = updatePassword ? newPassword : player.password;

        try {
            // Update player through service
            if(adminServiceServant.updatePlayerDetails(player.player_id, finalUsername, finalPassword)){
                // Update local player model
                if(updateUsername) player.username = finalUsername;
                if(updatePassword) player.password = finalPassword;

                // Show success message
                showAlert(Alert.AlertType.INFORMATION, "Success",
                        "Player updated successfully!\n" +
                                "ID: " + player.player_id + "\n" +
                                "Username: " + player.username);

                // Close the window
                Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
                stage.close();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Failed to update player details");
            }
        } catch (InvalidInputException e) {
            showAlert(Alert.AlertType.ERROR, "Update Failed",
                    "Username '" + finalUsername + "' is already taken");
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to update player: " + e.getMessage());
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