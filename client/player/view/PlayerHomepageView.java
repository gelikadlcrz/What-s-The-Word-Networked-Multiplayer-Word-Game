package player.view;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;

public class PlayerHomepageView extends Application {

    @Override
    public void start(Stage stage) throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("/fxml/player/PlayerHomepage.fxml"));
        Scene scene = new Scene(fxmlLoader.load(), 900, 600);
        scene.getStylesheets().add(getClass().getResource("/styles/Player.css").toExternalForm());
        stage.setTitle("What's The Word?");
        Font font = Font.loadFont(getClass().getResource("/assets/fonts/Borel-Regular.ttf").toExternalForm(), 10);
//        Font fontPoppins = Font.loadFont(getClass().getResource("/assets/fonts/Poppins-Regular.ttf").toExternalForm(), 10);
//        Font fontPoppinsBold = Font.loadFont(getClass().getResource("/assets/fonts/Poppins-Bold.ttf").toExternalForm(), 10);



        stage.setResizable(false);
        stage.setScene(scene);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.show();
        System.out.println(getClass().getResource("/assets/background-img.png"));

    }
}
