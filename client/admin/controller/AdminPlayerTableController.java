package admin.controller;

import common.model.player.PlayerModel;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import servant.AdminServiceServant;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class AdminPlayerTableController {

    @FXML private ImageView backButton;
    @FXML private ImageView deleteButton;
    @FXML private ImageView searchButton;
    @FXML private TableView<PlayerModel> allPlayersTable;
    @FXML private AnchorPane mainPane;
    @FXML private TextField searchTextField;

    @FXML private TableColumn<PlayerModel, String> usernameColumn;
    @FXML private TableColumn<PlayerModel, Integer> winsColumn;
    @FXML private TableColumn<PlayerModel, Void> editColumn;
    @FXML private TableColumn<PlayerModel, Void> deleteColumn;

    private final AdminServiceServant adminServiceServant = new AdminServiceServant();
    private final ObservableList<PlayerModel> players = FXCollections.observableArrayList();
    private final List<PlayerModel> selectedForDeletion = new ArrayList<>();
    private FilteredList<PlayerModel> filteredData;

    @FXML
    public void initialize() {
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        winsColumn.setCellValueFactory(new PropertyValueFactory<>("totalWinCount"));

        setupCustomCellValueFactories();

        // Setup custom columns
        setupEditColumn();
        setupDeleteColumn();

        // Load initial data and setup search
        loadPlayers();
        setupSearch();

        // Setup button event handlers
        backButton.setOnMouseClicked(this::goBackToHomepage);
        deleteButton.setOnMouseClicked(this::handleDeletePlayers);
        searchButton.setOnMouseClicked(this::filterPlayers);
    }


    private void setupCustomCellValueFactories() {
        // Custom username cell value factory
        usernameColumn.setCellValueFactory(cellData -> {
            PlayerModel player = cellData.getValue();
            if (player != null) {
                // Try different possible field names/getters
                try {
                    // Direct field access
                    if (player.username != null) return new javafx.beans.property.SimpleStringProperty(player.username);

                    // Try reflection for getter methods
                    java.lang.reflect.Method[] methods = player.getClass().getMethods();
                    for (java.lang.reflect.Method method : methods) {
                        String methodName = method.getName().toLowerCase();
                        if ((methodName.equals("getusername") || methodName.equals("getname") ||
                                methodName.equals("getplayername")) && method.getParameterCount() == 0) {
                            Object result = method.invoke(player);
                            if (result != null) {
                                return new javafx.beans.property.SimpleStringProperty(result.toString());
                            }
                        }
                    }

                    // Try common field names using reflection
                    java.lang.reflect.Field[] fields = player.getClass().getFields();
                    for (java.lang.reflect.Field field : fields) {
                        String fieldName = field.getName().toLowerCase();
                        if (fieldName.contains("username") || fieldName.contains("name")) {
                            Object value = field.get(player);
                            if (value != null) {
                                return new javafx.beans.property.SimpleStringProperty(value.toString());
                            }
                        }
                    }
                } catch (Exception e) {
                    System.err.println("Error accessing username: " + e.getMessage());
                }
            }
            return new javafx.beans.property.SimpleStringProperty("N/A");
        });

        // Custom wins cell value factory
        winsColumn.setCellValueFactory(cellData -> {
            PlayerModel player = cellData.getValue();
            if (player != null) {
                try {
                    // Try direct field access first
                    java.lang.reflect.Field[] fields = player.getClass().getFields();
                    for (java.lang.reflect.Field field : fields) {
                        String fieldName = field.getName().toLowerCase();
                        if (fieldName.contains("win") || fieldName.contains("total")) {
                            Object value = field.get(player);
                            if (value instanceof Number) {
                                return new javafx.beans.property.SimpleObjectProperty<>((Integer) value);
                            }
                        }
                    }

                    // Try getter methods
                    java.lang.reflect.Method[] methods = player.getClass().getMethods();
                    for (java.lang.reflect.Method method : methods) {
                        String methodName = method.getName().toLowerCase();
                        if ((methodName.contains("win") || methodName.contains("total")) &&
                                method.getParameterCount() == 0) {
                            Object result = method.invoke(player);
                            if (result instanceof Number) {
                                return new javafx.beans.property.SimpleObjectProperty<>((Integer) result);
                            }
                        }
                    }
                } catch (Exception e) {
                    System.err.println("Error accessing win count: " + e.getMessage());
                }
            }
            return new javafx.beans.property.SimpleObjectProperty<>(0);
        });
    }
    private void loadPlayers() {
        try {
            players.clear();
            selectedForDeletion.clear(); // Clear selection when reloading

            PlayerModel[] allPlayers = adminServiceServant.getAllPlayers();
            System.out.println(allPlayers.length + " Players Found");

            if (allPlayers != null && allPlayers.length > 0) {
                players.addAll(allPlayers);
            }

            // Refresh the table display
            allPlayersTable.refresh();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to load players: " + e.getMessage());
        }
    }

    private void setupEditColumn() {
        editColumn.setCellFactory(param -> new TableCell<PlayerModel, Void>() {
            private final Button editButton = new Button();
            private final ImageView editIcon = new ImageView();

            {
                // Load edit icon
                try {
                    Image image = new Image(Objects.requireNonNull(
                            getClass().getResourceAsStream("/assets/editIcon.png")));
                    editIcon.setImage(image);
                    editIcon.setFitWidth(16);
                    editIcon.setFitHeight(16);
                    editButton.setGraphic(editIcon);
                } catch (Exception e) {
                    editButton.setText("Edit"); // Fallback if image not found
                }

                editButton.getStyleClass().add("edit-button");
                editButton.setOnAction(event -> {
                    PlayerModel player = getTableView().getItems().get(getIndex());
                    openEditPlayerView(player);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    setGraphic(editButton);
                }
            }
        });
    }

    private void setupDeleteColumn() {
        deleteColumn.setCellFactory(param -> new TableCell<PlayerModel, Void>() {
            private final CheckBox checkBox = new CheckBox();

            {
                checkBox.selectedProperty().addListener((observable, oldValue, newValue) -> {
                    if (getIndex() >= 0 && getIndex() < getTableView().getItems().size()) {
                        PlayerModel player = getTableView().getItems().get(getIndex());
                        if (newValue) {
                            if (!selectedForDeletion.contains(player)) {
                                selectedForDeletion.add(player);
                            }
                        } else {
                            selectedForDeletion.remove(player);
                        }
                        System.out.println("Selected for deletion: " + selectedForDeletion.size() + " players");
                    }
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null);
                } else {
                    PlayerModel player = getTableView().getItems().get(getIndex());
                    checkBox.setSelected(selectedForDeletion.contains(player));
                    setGraphic(checkBox);
                }
            }
        });
    }

    private void setupSearch() {
        filteredData = new FilteredList<>(players, p -> true);

        // Listen for changes in search text field
        searchTextField.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(player -> {
                // If search text is empty, show all players
                if (newValue == null || newValue.trim().isEmpty()) {
                    return true;
                }

                String lowerCaseFilter = newValue.toLowerCase().trim();

                // Search in username (case-insensitive)
                return player.username != null &&
                        player.username.toLowerCase().contains(lowerCaseFilter);
            });
        });

        // Bind sorted data to table
        SortedList<PlayerModel> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(allPlayersTable.comparatorProperty());
        allPlayersTable.setItems(sortedData);
    }

    private void filterPlayers(MouseEvent event) {
        // The real-time search already handles filtering,
        // but this method can be used for additional search logic if needed
        String searchTerm = searchTextField.getText().trim();
        System.out.println("Manual search triggered for: " + searchTerm);

        // Force refresh of the filter
        if (filteredData != null) {
            filteredData.setPredicate(player -> {
                if (searchTerm.isEmpty()) {
                    return true;
                }
                return player.username != null &&
                        player.username.toLowerCase().contains(searchTerm.toLowerCase());
            });
        }
    }

    private void openEditPlayerView(PlayerModel player) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminEditPlayer.fxml"));
            Parent editView = loader.load();

            AdminEditPlayerController controller = loader.getController();
            controller.setPlayerData(player);

            Stage editStage = new Stage();
            editStage.initModality(Modality.APPLICATION_MODAL);
            editStage.initOwner(allPlayersTable.getScene().getWindow());
            editStage.setTitle("Edit Player: " + player.username);
            editStage.setScene(new Scene(editView));
            editStage.setResizable(false);
            editStage.showAndWait();

            // Reload players after editing
            loadPlayers();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Could not open edit view: " + e.getMessage());
        }
    }

    private void handleDeletePlayers(MouseEvent event) {
        // Check if any players are selected
        if (selectedForDeletion.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "No Selection",
                    "Please select at least one player to delete by checking the boxes in the delete column.");
            return;
        }

        // Build confirmation message
        StringBuilder message = new StringBuilder();
        if (selectedForDeletion.size() == 1) {
            message.append("Are you sure you want to delete this player?\n\n");
            message.append("• ").append(selectedForDeletion.get(0).username);
        } else {
            message.append("Are you sure you want to delete these ").append(selectedForDeletion.size()).append(" players?\n\n");
            for (PlayerModel player : selectedForDeletion) {
                message.append("• ").append(player.username).append("\n");
            }
        }

        // Show confirmation dialog
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirm Deletion");
        confirmation.setHeaderText("Delete " + selectedForDeletion.size() +
                (selectedForDeletion.size() == 1 ? " player?" : " players?"));
        confirmation.setContentText(message.toString());

        Optional<ButtonType> result = confirmation.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            deleteSelectedPlayers();
        }
    }

    private void deleteSelectedPlayers() {
        int successCount = 0;
        int totalCount = selectedForDeletion.size();
        List<String> failedDeletions = new ArrayList<>();

        // Create a copy to avoid concurrent modification
        List<PlayerModel> playersToDelete = new ArrayList<>(selectedForDeletion);

        for (PlayerModel player : playersToDelete) {
            try {
                if (adminServiceServant.deletePlayer(player.player_id)) {
                    players.remove(player);
                    successCount++;
                } else {
                    failedDeletions.add(player.username);
                }
            } catch (Exception e) {
                failedDeletions.add(player.username + " (Error: " + e.getMessage() + ")");
            }
        }

        // Clear selection and refresh table
        selectedForDeletion.clear();
        allPlayersTable.refresh();

        // Show result message
        if (successCount == totalCount) {
            showAlert(Alert.AlertType.INFORMATION, "Success",
                    "Successfully deleted " + successCount +
                            (successCount == 1 ? " player." : " players."));
        } else if (successCount > 0) {
            showAlert(Alert.AlertType.WARNING, "Partial Success",
                    "Deleted " + successCount + " out of " + totalCount + " players.\n" +
                            "Failed to delete: " + String.join(", ", failedDeletions));
        } else {
            showAlert(Alert.AlertType.ERROR, "Error",
                    "Failed to delete any players.\n" +
                            "Failed players: " + String.join(", ", failedDeletions));
        }
    }

    private void goBackToHomepage(MouseEvent event) {
        try {
            // Close current window
            Stage currentStage = (Stage) ((Node) event.getSource()).getScene().getWindow();

            // Load admin homepage
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminHomepage.fxml"));
            Parent root = loader.load();

            // Update current stage instead of creating new one
            Scene scene = new Scene(root);
            currentStage.setScene(scene);
            currentStage.setTitle("What's The Word? - Admin Homepage");

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Navigation Error",
                    "Could not load homepage: " + e.getMessage());
        }
    }


    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.initOwner(allPlayersTable.getScene().getWindow());
        alert.showAndWait();
    }


    public void refreshPlayers() {
        loadPlayers();
    }
}