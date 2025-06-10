package player.controller;

import javafx.fxml.FXML;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

public class LetterController {
    @FXML
    private Text letterText;
    Font poppinsBold = Font.loadFont("/assets/fonts/Poppins-Bold.ttf",19);

    public void setLetter(char c) {
        letterText.setText(String.valueOf(c));
    }

    public String getLetter(){
       return letterText.getText();
    }
}
