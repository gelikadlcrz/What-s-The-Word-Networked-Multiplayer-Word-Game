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
    }

    @FXML
    public void handleEditPlayer(ActionEvent event){
        String username = usernameTextField.getText().trim();
        String password = passwordTextField.getText().trim();

        // Validate input
        if (username.isEmpty() || password.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Input Error", "Username or password cannot be empty");
            return;
        }

        try {
            // Create player through service
            if(adminServiceServant.updatePlayerDetails(player.player_id, username, password)){
                Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
                stage.close();

                // Show success message
                showAlert(Alert.AlertType.INFORMATION, "Success",
                        "Player edited successfully!\n" +
                                "ID: " + player.player_id + "\n" +
                                "Username: " + username);

                // Clear fields for next entry
                usernameTextField.clear();
                passwordTextField.clear();
            }else{
                showAlert(Alert.AlertType.ERROR, "Error", "Failed to edit player");
            }

        } catch (InvalidInputException e) {
            showAlert(Alert.AlertType.ERROR, "Edit Player Failed", "Username already exists");
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to edit player: " + e.getMessage());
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
