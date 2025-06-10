package player.controller;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import player.controller.PlayerGameController;

public class gametester extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/PlayerGame.fxml"));
            Scene scene = new Scene(loader.load());
            PlayerGameController controller = loader.getController();
            // controller.initData(app, player, gameDetails, gameService);
            controller.setLetterBox("Hello".length());// sample word
            primaryStage.setTitle("What's The Word - Player Game");
            primaryStage.setScene(scene);
            primaryStage.show();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
