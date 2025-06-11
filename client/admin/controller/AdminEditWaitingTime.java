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
public class AdminEditWaitingTime {
    @FXML
    private TextField waitingTimeTextField;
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

        waitingTimeTextField.setTextFormatter(
                new TextFormatter<>(new IntegerStringConverter(), 0, integerFilter)
        );

        // Load current waiting time
        loadCurrentWaitingTime();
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

            int waitingTime = Integer.parseInt(input);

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