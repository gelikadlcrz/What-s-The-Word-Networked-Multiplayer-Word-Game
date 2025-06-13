package admin.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.util.converter.IntegerStringConverter;
import servant.AdminServiceServant;
import common.exceptions.InvalidInputException;

import java.util.function.UnaryOperator;
//TODO add a button to reset settings, add label for current value- prompt text won't show cause the text field is auto focused idk how to prevent it

public class AdminEditGameDuration {

    @FXML private TextField gameDurationTextField;
    @FXML private Button doneButton;
    private final AdminServiceServant adminServiceServant = new AdminServiceServant();
    private DropShadow dropShadow = new DropShadow(5, 2, 2, Color.web("#3D0BB2"));


    @FXML
    public void initialize() {

        // Load current duration
        loadCurrentDuration();
        dropShadow.setRadius(0);
        doneButton.setEffect(dropShadow);
    }

    private void loadCurrentDuration() {
        int currentDuration = adminServiceServant.getGameRoundDuration();
        gameDurationTextField.setPromptText(String.valueOf(currentDuration));
    }

    @FXML
    public void handleEditGameDuration(ActionEvent event) {
        try {
            // Get and validate input
            String input = gameDurationTextField.getText().trim();
            if (input.isEmpty()) {
                showAlert(Alert.AlertType.ERROR, "Input Error", "Duration cannot be empty");
                return;
            }

            //Moved number validation here
            int duration;
            try {
                duration= Integer.parseInt(input);
                if (duration <= 0) {
                    showAlert(Alert.AlertType.ERROR, "Input Error", "Duration must be greater than 0");
                    return;
                }
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.ERROR, "Input Error", "Invalid input. Please enter a whole number only");
                return;
            }

            int currentDuration = adminServiceServant.getGameRoundDuration();
            if(currentDuration == duration){
                showAlert(Alert.AlertType.ERROR, "Input Error", "Duration is already set to " + currentDuration);
                return;
            }

            // Update duration through service
            boolean success = adminServiceServant.setGameRoundDuration(duration);

            if (success) {
                Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
                stage.close();
                showAlert(Alert.AlertType.INFORMATION, "Success",
                        "Game round duration updated to " + duration + " seconds");
            } else {
                showAlert(Alert.AlertType.ERROR, "Update Failed", "Failed to update game duration");
            }
        } catch (InvalidInputException e) {
            showAlert(Alert.AlertType.ERROR, "Invalid Input", e.getMessage());
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.ERROR, "Invalid Format", "Please enter a valid number");
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to update duration: " + e.getMessage());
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