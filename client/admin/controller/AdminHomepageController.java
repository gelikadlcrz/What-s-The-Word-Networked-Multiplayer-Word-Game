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
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import player.controller.PlayerLogInController;
import servant.AdminServiceServant;

import java.io.IOException;
import java.util.Objects;

public class AdminHomepageController {
    @FXML
    Button createPlayerButton;
    @FXML
    Button gameDurationButton;
    @FXML
    Button viewAllPlayersButton;
    @FXML
    Button lobbyTimeButton;
    @FXML
    Button logoutButton;
    @FXML
    Button resetButton;
    @FXML
    AnchorPane mainPane;

    private final AdminServiceServant adminServiceServant = new AdminServiceServant();
    WhatsTheWordApplication application;
    public void initialize(){
        viewAllPlayersButton.setOnAction(actionEvent -> {
            try {
                Parent table = FXMLLoader.load(getClass().getResource("/fxml/admin/AdminPlayerTable.fxml"));
                mainPane.getChildren().setAll(table);
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }
    public void setApplication(WhatsTheWordApplication application){
        this.application = application;
    }

    @FXML
    public void handleCreatePlayer(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminCreatePlayer.fxml"));
        Parent root = loader.load();

        Stage stage = new Stage();
        stage.setScene(new Scene(root));
        stage.setTitle("Admin Create Player");
        stage.show();
    }
    @FXML
    public void handleEditGameDuration(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminEditGameDuration.fxml"));
        Parent root = loader.load();

        Stage stage = new Stage();
        stage.setScene(new Scene(root));
        stage.setTitle("Edit Game Duration");
        stage.show();

    }
    @FXML
    public void handleEditLobbyTime(ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/admin/AdminEditWaitingTime.fxml"));
        Parent root = loader.load();

        Stage stage = new Stage();
        stage.setScene(new Scene(root));
        stage.setTitle("Edit Lobby Waiting Time");
        stage.show();
    }
    @FXML
    public void handleLogout() throws IOException {
        if (logoutButton != null) {
            logoutButton.setOnMouseClicked(event -> {
                try {
                    Stage currentStage = (Stage) ((Node) event.getSource()).getScene().getWindow();

                    FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/PlayerLogIn.fxml"));
                    Parent root = loader.load();
                    PlayerLogInController controller= loader.getController();
                    controller.setApplication(this.application);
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
    @FXML
    public void handleResetSettings(){
        if(adminServiceServant.resetGameSettings()){
            showAlert(Alert.AlertType.INFORMATION, "Success!", "Game Settings successfully reset");
        }else{
            showAlert(Alert.AlertType.ERROR, "Error!", "An error occured while attempting to reset game settings");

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
