package player.controller;

import common.model.player.PlayerModel;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.StringProperty;

public class PlayerRankingWrapper {
    private final SimpleIntegerProperty rank;
    private final SimpleStringProperty username;
    private final SimpleIntegerProperty wins;

    public PlayerRankingWrapper(PlayerModel playerModel) {
        this.rank = new SimpleIntegerProperty(playerModel.player_id);
        this.username = new SimpleStringProperty(playerModel.username);
        this.wins = new SimpleIntegerProperty(playerModel.totalWinCount); // Use totalWinCount for wins
    }

    public IntegerProperty rankProperty() { return rank; }
    public StringProperty usernameProperty() { return username; }
    public IntegerProperty winsProperty() { return wins; }
}