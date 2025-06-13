package admin.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.AnchorPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.converter.IntegerStringConverter;
import servant.AdminServiceServant;
import common.exceptions.InvalidInputException;

import java.util.function.UnaryOperator;

//TODO add a button to reset settings, add label for current value- prompt text won't show cause the text field is auto focused idk how to prevent it
public class AdminEditWaitingTime {

    @FXML private TextField waitingTimeTextField;
    @FXML private Button doneButton;
    private final AdminServiceServant adminServiceServant = new AdminServiceServant();
    private DropShadow dropShadow = new DropShadow(5, 2, 2, Color.web("#3D0BB2"));


    @FXML
    public void initialize() {
        // Load current waiting time
        loadCurrentWaitingTime();
        dropShadow.setRadius(0);
        doneButton.setEffect(dropShadow);
    }

    private void loadCurrentWaitingTime() {
        int currentWaitingTime = adminServiceServant.getGameLobbyWaitingDuration();
        waitingTimeTextField.setPromptText(String.valueOf(currentWaitingTime));
    }

    @FXML
    public void handleEditWaitingTime(ActionEvent event) {
        try {
            // Get and validate input
            String input = waitingTimeTextField.getText().trim();
            if (input.isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Input Error", "Waiting time cannot be empty");
                return;
            }
            //Moved number validation here
            int waitingTime;
            try {
                waitingTime= Integer.parseInt(input);
                if (waitingTime <= 0) {
                    showAlert(Alert.AlertType.ERROR, "Input Error", "Waiting time must be greater than 0");
                    return;
                }
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.ERROR, "Input Error", "Invalid input. Please enter a whole number only");
                return;
            }

            int currentWaiting = adminServiceServant.getGameLobbyWaitingDuration();
            if(currentWaiting == waitingTime){
                showAlert(Alert.AlertType.ERROR, "Input Error", "Waiting Time is already set to " + currentWaiting);
                return;
            }

            // Update waiting time through service
            boolean success = adminServiceServant.setGameLobbyWaitingDuration(waitingTime);

            if (success) {
                Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
                stage.close();
                showAlert(Alert.AlertType.INFORMATION, "Success",
                        "Lobby waiting time updated to " + waitingTime + " seconds");
            } else {
                showAlert(Alert.AlertType.ERROR, "Update Failed", "Failed to update waiting time");
            }
        } catch (InvalidInputException e) {
            showAlert(Alert.AlertType.ERROR, "Invalid Input", e.getMessage());
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Invalid Format", "Please enter a valid number");
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to update waiting time: " + e.getMessage());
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