package admin.controller;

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
import common.exceptions.InvalidInputException;
import common.model.player.PlayerModel;

//TODO double check if these are the only two fields to be inserted
public class AdminCreatePlayerController {

    @FXML private TextField usernameTextField;
    @FXML private TextField passwordTextField;
    @FXML private Button doneButton;
    private final AdminServiceServant adminServiceServant = new AdminServiceServant();

    private DropShadow dropShadow = new DropShadow(5, 2, 2, Color.web("#3D0BB2"));

    public void initialize(){
        dropShadow.setRadius(0);
        doneButton.setEffect(dropShadow);
    }
    // Not sure yet if only these fields will be input, will updated if kulang
    @FXML
    public void handleCreatePlayer(ActionEvent event) {
        String username = usernameTextField.getText().trim();
        String password = passwordTextField.getText().trim();

        // Validate input
        if (username.isEmpty() || password.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Input Error", "Username or password cannot be empty");
            return;
        }

        try {
            // Create player through service
            PlayerModel player = adminServiceServant.createPlayer(username, password);

            Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            stage.close();

            // Show success message
            showAlert(Alert.AlertType.INFORMATION, "Success",
                    "Player created successfully!\n" +
                            "ID: " + player.player_id + "\n" +
                            "Username: " + player.username);

            // Clear fields for next entry
            usernameTextField.clear();
            passwordTextField.clear();
        } catch (InvalidInputException e) {
            showAlert(Alert.AlertType.ERROR, "Creation Failed", "Username already exists");
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to create player: " + e.getMessage());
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