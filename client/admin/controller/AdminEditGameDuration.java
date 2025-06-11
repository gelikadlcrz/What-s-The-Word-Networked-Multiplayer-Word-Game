package admin.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.stage.Stage;
import javafx.util.converter.IntegerStringConverter;
import servant.AdminServiceServant;
import common.exceptions.InvalidInputException;

import java.util.function.UnaryOperator;
//TODO close window after editing, when button is clicked if there are no changes window should close to prevent
// duplicate entries in db, also perhaps add a button to reset settings
public class AdminEditGameDuration {

    @FXML private TextField gameDurationTextField;
    private final AdminServiceServant adminServiceServant = new AdminServiceServant();

    @FXML
    public void initialize() {
        // Set text formatter to only allow numbers
        UnaryOperator<TextFormatter.Change> integerFilter = change -> {
            String newText = change.getControlNewText();
            if (newText.matches("\\d*")) {
                return change;
            }
            return null;
        };

        gameDurationTextField.setTextFormatter(
                new TextFormatter<>(new IntegerStringConverter(), 0, integerFilter)
        );

        // Load current duration
        loadCurrentDuration();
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

            int duration = Integer.parseInt(input);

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