package player.view;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;


public class PlayerGameView extends Application {
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) throws IOException {
        Parent root = FXMLLoader.load(getClass().getResource("/fxml/player/PlayerGame.fxml"));
        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/styles/Player.css").toExternalForm());
        stage.setTitle("What's The Word?");
        Font font = Font.loadFont(getClass().getResource("/assets/fonts/Borel-Regular.ttf").toExternalForm(), 10);
        Font fontPoppins = Font.loadFont(getClass().getResource("/assets/fonts/Poppins-Regular.ttf").toExternalForm(), 10);
        Font fontPoppinsBold = Font.loadFont(getClass().getResource("/assets/fonts/Poppins-Bold.ttf").toExternalForm(), 10);


        stage.setResizable(false);
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.show();
        System.out.println(getClass().getResource("/assets/background-img.png"));
    }
}
