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

    @FXML
    public void initialize() {
        usernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
        winsColumn.setCellValueFactory(new PropertyValueFactory<>("totalWinCount"));

        setupEditColumn();
        setupDeleteColumn();
        loadPlayers();
        setupSearch();

        backButton.setOnMouseClicked(this::goBackToHomepage);
        deleteButton.setOnMouseClicked(event -> handleDeletePlayers());
        searchButton.setOnMouseClicked(event -> filterPlayers());
    }

    private void loadPlayers() {
        players.clear();
        PlayerModel[] allPlayers = adminServiceServant.getAllPlayers();
        System.out.println(allPlayers.length + " Players Found");
        if (allPlayers != null) {
            players.addAll(allPlayers);
        }

        allPlayersTable.setItems(players);
    }

    private void setupEditColumn() {
        editColumn.setCellFactory(param -> new TableCell() {
            private final Button editButton = new Button();

            {
                editButton.setGraphic(new ImageView(new Image(
                        Objects.requireNonNull(getClass().getResourceAsStream("/assets/editIcon.png"))
                )));
                editButton.getStyleClass().add("edit-button");
                editButton.setOnAction(event -> {
                    PlayerModel player = (PlayerModel) getTableView().getItems().get(getIndex());
                    openEditPlayerView(player);
                });
            }

            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(editButton);
                }
            }
        });
    }

    private void setupDeleteColumn() {
        deleteColumn.setCellFactory(param -> new TableCell() {
            private final CheckBox checkBox = new CheckBox();

            {
                checkBox.selectedProperty().addListener((observable, oldValue, newValue) -> {
                    PlayerModel player = (PlayerModel) getTableView().getItems().get(getIndex());
                    if (newValue) {
                        selectedForDeletion.add(player);
                    } else {
                        selectedForDeletion.remove(player);
                    }
                });
            }

            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    PlayerModel player = (PlayerModel) getTableView().getItems().get(getIndex());
                    checkBox.setSelected(selectedForDeletion.contains(player));
                    setGraphic(checkBox);
                }
            }
        });
    }

    private void setupSearch() {
        FilteredList<PlayerModel> filteredData = new FilteredList<>(players, p -> true);

        searchTextField.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(player -> {
                if (newValue == null || newValue.isEmpty()) {
                    return true;
                }
                String lowerCaseFilter = newValue.toLowerCase();
                return player.username.toLowerCase().contains(lowerCaseFilter);
            });
        });

        SortedList<PlayerModel> sortedData = new SortedList<>(filteredData);
        sortedData.comparatorProperty().bind(allPlayersTable.comparatorProperty());
        allPlayersTable.setItems(sortedData);
    }

    private void filterPlayers() {
        String searchTerm = searchTextField.getText().trim().toLowerCase();
        if (searchTerm.isEmpty()) {
            allPlayersTable.setItems(players);
            return;
        }

        ObservableList<PlayerModel> filteredPlayers = FXCollections.observableArrayList();
        for (PlayerModel player : players) {
            if (player.username.toLowerCase().contains(searchTerm)) {
                filteredPlayers.add(player);
            }
        }
        allPlayersTable.setItems(filteredPlayers);
    }

    private void openEditPlayerView(PlayerModel player) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminEditPlayer.fxml"));
            Parent editView = loader.load();

            AdminEditPlayerController controller = loader.getController();
            controller.setPlayerData(player);

            Stage editStage = new Stage();
            editStage.initModality(Modality.APPLICATION_MODAL);
            editStage.setTitle("Edit Player: " + player.username);
            editStage.setScene(new Scene(editView));
            editStage.setResizable(false);
            editStage.showAndWait();

            loadPlayers();
        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", "Could not open edit view");
        }
    }

    private void handleDeletePlayers() {
        if (selectedForDeletion.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select at least one player to delete");
            return;
        }

        StringBuilder message = new StringBuilder("Are you sure you want to delete the following players?\n");
        for (PlayerModel player : selectedForDeletion) {
            message.append("\n• ").append(player.username);
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Confirm Deletion");
        confirmation.setHeaderText("Delete " + selectedForDeletion.size() + " player(s)?");
        confirmation.setContentText(message.toString());

        Optional<ButtonType> result = confirmation.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            deleteSelectedPlayers();
        }
    }

    private void deleteSelectedPlayers() {
        int successCount = 0;
        for (PlayerModel player : selectedForDeletion) {
            if (adminServiceServant.deletePlayer(player.player_id)) {
                players.remove(player);
                successCount++;
            }
        }

        if (successCount > 0) {
            showAlert(Alert.AlertType.INFORMATION, "Success",
                    "Deleted " + successCount + " player(s) successfully");
        } else {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to delete players");
        }

        selectedForDeletion.clear();
        allPlayersTable.refresh();
    }

    private void goBackToHomepage(MouseEvent event) {
        try {
            // Close current window
            Stage currentStage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            currentStage.close();

            // Load admin homepage
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminHomepage.fxml"));
            Parent root = loader.load();

            // Create new stage
            Stage homepageStage = new Stage();
            Scene scene = new Scene(root);

            // Set stage properties
            homepageStage.setScene(scene);
            homepageStage.setTitle("What's The Word? - Admin Homepage");
            homepageStage.show();
        } catch (IOException e) {
            e.printStackTrace();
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
