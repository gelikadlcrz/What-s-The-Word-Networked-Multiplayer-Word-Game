package application;

import callback.GameCallbackImpl;
import common.model.game.GameModel;
import common.model.player.PlayerModel;
import common.services.admin.AdminService;
import common.services.admin.AdminServiceHelper;
import common.services.game.GameCallback;
import common.services.game.GameCallbackHelper;
import common.services.game.GameService;
import common.services.game.GameServiceHelper;
import common.services.player.PlayerService;
import common.services.player.PlayerServiceHelper;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.DialogPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import org.omg.CORBA.ORB;
import org.omg.CORBA.ORBPackage.InvalidName;
import org.omg.CosNaming.NameComponent;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;
import org.omg.CosNaming.NamingContextPackage.CannotProceed;
import org.omg.CosNaming.NamingContextPackage.NotFound;
import org.omg.PortableServer.POA;
import org.omg.PortableServer.POAHelper;
import org.omg.PortableServer.POAManagerPackage.AdapterInactive;
import org.omg.PortableServer.POAPackage.ServantNotActive;
import org.omg.PortableServer.POAPackage.WrongPolicy;
import player.controller.PlayerGameController;
import player.controller.PlayerHomepageController;
import player.controller.PlayerLobbyController;
import player.controller.PlayerLogInController;

import java.io.IOException;
import java.util.List;
import java.util.Properties;

public class WhatsTheWordApplication extends Application {

    // ORB-related
    private ORB orb;
    private NamingContextExt namingContextRef;

    // GameCallback instance and servant class
    private GameCallback gameCallback;
    private GameCallbackImpl gameCallbackImpl;

    // Services implemented by server
    private GameService gameService;
    private PlayerService playerService;
    private AdminService adminService;

    // Tracking
    private PlayerModel currentPlayerSession;
    private Object activeController;

    private Stage primaryStage; // UI stages

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void init() throws Exception {
        super.init();

        try {
            loadFonts();
            initializeORBAndServices();
        } catch (Exception e) {
            System.err.println("Error during ORB initialization:" + e.getMessage());
            e.printStackTrace();

            Platform.runLater(() -> {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Connection Error");
                alert.setHeaderText("Failed to Connect to Server");
                alert.setContentText("Could not initialize connection to the game server.\nPlease ensure the server is running and you have network connectivity.\n\nDetails: " + e.getMessage());
                alert.showAndWait();
                Platform.exit();
            });
        }
    }

    public void initializeORBAndServices() throws InvalidName, AdapterInactive, WrongPolicy, ServantNotActive, org.omg.CosNaming.NamingContextPackage.InvalidName, CannotProceed, NotFound {
        Properties props = new Properties();
        props.put("org.omg.CORBA.ORBInitialPort", "1134"); // port
        props.put("org.omg.CORBA.ORBInitialHost", "192.168.1.103"); // server ip

        orb = ORB.init(new String[]{}, props);

        POA rootPOA = POAHelper.narrow(orb.resolve_initial_references("RootPOA"));
        rootPOA.the_POAManager().activate();

        org.omg.CORBA.Object objRef = orb.resolve_initial_references("NameService");
        namingContextRef = NamingContextExtHelper.narrow(objRef);

        this.gameCallbackImpl = new GameCallbackImpl(this);
        org.omg.CORBA.Object callbackRef = rootPOA.servant_to_reference(this.gameCallbackImpl);
        this.gameCallback = GameCallbackHelper.narrow(callbackRef);

        System.out.println("Connecting to services...");

        NameComponent[] gameServicePath = namingContextRef.to_name("GameService");
        org.omg.CORBA.Object gameServiceObj = namingContextRef.resolve(gameServicePath);
        gameService = GameServiceHelper.narrow(gameServiceObj);

        NameComponent[] playerServicePath = namingContextRef.to_name("PlayerService");
        org.omg.CORBA.Object playerServiceObj = namingContextRef.resolve(playerServicePath);
        playerService = PlayerServiceHelper.narrow(playerServiceObj);

        NameComponent[] adminServicePath = namingContextRef.to_name("AdminService");
        org.omg.CORBA.Object adminServiceObj = namingContextRef.resolve(adminServicePath);
        adminService = AdminServiceHelper.narrow(adminServiceObj);

        System.out.println("\nSuccessfully connected to services.");

        // ORB Listener Thread
        Thread orbThread = new Thread(() -> {
            try {
                System.out.println("ORB listener thread started.");
                orb.run();
                System.out.println("ORB listener thread finished.");
            } catch (Exception e) {
                System.err.println("ORB run thread error: " + e);
                e.printStackTrace();
            }
        });

        orbThread.setDaemon(true);
        orbThread.start();
    }

    @Override
    public void start(Stage stage) throws Exception {
        this.primaryStage = stage;

        stage.setTitle("What's The Word?");
        stage.setResizable(false);
        stage.setMinWidth(900);
        stage.setMinHeight(600);

        showLoginScreen();
        primaryStage.show();
    }

    // Getters
    public GameService getGameService() {
        return gameService;
    }

    public PlayerService getPlayerService() {
        return playerService;
    }

    public AdminService getAdminService() {
        return adminService;
    }

    public GameCallback getGameCallback() {
        return gameCallback;
    }

    public GameCallbackImpl getGameCallbackImpl(){
        return gameCallbackImpl;
    }

    public PlayerModel getCurrentPlayerSession() {
        return currentPlayerSession;
    }

    // Controller setter for navigating views
    private void setActiveController(Object controller) {
        this.activeController = controller;
    }

    // Helper methods for loading views
    public void showLoginScreen() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/PlayerLogIn.fxml"));
            Parent root = loader.load();
            PlayerLogInController controller = loader.getController();
            controller.setApplication(this);
            this.activeController = controller;

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/styles/Player.css").toExternalForm());
            primaryStage.setScene(scene);
            primaryStage.setTitle("What's The Word? - Login");
        } catch (IOException e) {
            System.err.println("Failed to load Login screen: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void showPlayerHomepage(PlayerModel player, Stage previousStage) {
        if (player == null) {
            System.err.println("Player is null. Navigating back to login.");

            if (previousStage != null && previousStage != primaryStage && previousStage.isShowing()) {
                previousStage.close();
            }

            showLoginScreen();
            return;
        }

        this.currentPlayerSession = player;

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/PlayerHomepage.fxml"));

            if (loader.getLocation() == null) {
                System.err.println("PlayerHomepage.fxml NOT FOUND.");

                if (previousStage != null && previousStage != primaryStage && previousStage.isShowing()) {
                    previousStage.close();
                }

                showLoginScreen();
                return;
            }

            Parent root = loader.load();
            PlayerHomepageController controller = loader.getController();

            if (controller == null) {
                if (previousStage != null && previousStage != primaryStage && previousStage.isShowing()) {
                    previousStage.close();
                }

                showLoginScreen();
                return;
            }

            controller.initData(this, player);
            this.activeController = controller;

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/styles/Player.css").toExternalForm());

            primaryStage.setScene(scene);
            primaryStage.setTitle("What's The Word? - " + player.username);

            if (!primaryStage.isShowing()) {
                primaryStage.show();
            }

            primaryStage.toFront();

            if (previousStage != null && previousStage != primaryStage && previousStage.isShowing()) {
                previousStage.close();
            }

        } catch (IOException e) {
            System.err.println("Failed to load Homepage screen: " + e.getMessage());
            e.printStackTrace();

            if (previousStage != null && previousStage != primaryStage && previousStage.isShowing()) {
                previousStage.close();
            }

            showLoginScreen();
        } catch (Exception e) {
            e.printStackTrace();

            if (previousStage != null && previousStage != primaryStage && previousStage.isShowing()) {
                previousStage.close();
            }

            showLoginScreen();
        }
    }

    public void showPlayerLobby(int gameID, int lobbyWaitingTimeSeconds) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/PlayerLobby.fxml"));
            Parent root = loader.load();

            PlayerLobbyController controller = loader.getController();
            controller.initData(this, currentPlayerSession, getPlayerService(), getGameService(), lobbyWaitingTimeSeconds);
            controller.setLobbyGameID(gameID);
            setActiveController(controller);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/styles/Player.css").toExternalForm());
            primaryStage.setScene(scene);
            primaryStage.setTitle("What's The Word? - Lobby");
        } catch (IOException e) {
            System.err.println("Failed to load Lobby screen: " + e.getMessage());
            e.printStackTrace();

            showPlayerHomepage(currentPlayerSession, null);
        }
    }

    public void showPlayerGameScreen(GameModel gameDetails) { // currentPlayerSession is used internally
        if (currentPlayerSession == null) {
            System.err.println("CurrentPlayerSession is null. Unable to show game screen.");
            return;
        }

        // Current player validation
        boolean isPlayerInThisGame = false;
        for (int player_id : gameDetails.player_ids) {
            if (player_id == currentPlayerSession.player_id) {
                isPlayerInThisGame = true;
                break;
            }
        }

        if (!isPlayerInThisGame) {
            System.err.print("Player " + currentPlayerSession.username + " is not part of this game (GAME ID: " + gameDetails.game_id + ").");
            return;
        }

        if (activeController instanceof PlayerLobbyController) {
            PlayerLobbyController lobbyController = (PlayerLobbyController) activeController;
            System.out.println("Switching from game lobby...");
            lobbyController.stopClientLobbyTimer();
        }

        // Load game window
        try {
            System.out.println("Displaying game window...");
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/PlayerGame.fxml"));
            Parent root = loader.load();

            PlayerGameController controller = loader.getController();
            if (controller == null) {
                System.err.println("PlayerGameController is null.");
                showPlayerHomepage(currentPlayerSession, null);
                return;
            }

            int roundNumber = gameDetails.currentRoundNumber;

            String word = gameDetails.roundsPlayed[roundNumber - 1].wordToGuess;

            controller.initData(this, currentPlayerSession, gameDetails, getGameService());
            controller.setLetterBox(word.length());
            setActiveController(controller);

            Scene scene = new Scene(root);
            scene.getStylesheets().add(getClass().getResource("/styles/Player.css").toExternalForm());
            primaryStage.setScene(scene);
            primaryStage.setTitle("What's The Word? - Game ID: " + gameDetails.game_id + " (" + currentPlayerSession.username + ")");

            if (!primaryStage.isShowing()) {
                primaryStage.show();
            }

            primaryStage.toFront();
        } catch (IOException ioe) {
            System.err.println("Failed to load game screen");
            ioe.printStackTrace();
            showPlayerHomepage(currentPlayerSession, null);
        } catch (Exception e) {
            System.err.println("An unexpected error occurred while loading player game screen: " + e.getMessage());
            e.printStackTrace();
            showPlayerHomepage(currentPlayerSession, null);
        }
    }

    // ------ CALLBACK HANDLER METHODS --------------
    public void handleLobbyTimeout(String errorMessage) {
        System.out.println("handleLobbyTimeout called: " + errorMessage);

        if (activeController instanceof PlayerLobbyController) {
            PlayerLobbyController lobbyController = (PlayerLobbyController) activeController;
            lobbyController.processLobbyTimeout(errorMessage);
        } else {
            if (currentPlayerSession != null) {
                System.out.println("Navigating back to homepage...");
                showPlayerHomepage(currentPlayerSession, null);
            }
        }
    }

    public void handlePlayerJoinedLobby(PlayerModel player) {
        System.out.println("handlePlayerJoinedLobby called for: " + player.username);

        if (activeController instanceof PlayerLobbyController) {
            PlayerLobbyController lobbyController = (PlayerLobbyController) activeController;
            lobbyController.addPlayerToView(player);
        }
    }

    public void handlePlayerLeftLobby(PlayerModel player) {
        System.out.println("handlePlayerLeftLobby called for: " + player.username);

        if (activeController instanceof PlayerLobbyController) {
            PlayerLobbyController lobbyController = (PlayerLobbyController) activeController;
            lobbyController.removePlayerFromView(player);
        }
    }

    public void handleGameEnd(GameModel game, PlayerModel winner) {
        System.out.println("handleGameEnd called for Game: " + game.game_id);

        Stage alertOwnerStage = primaryStage;

        if (activeController instanceof PlayerGameController) {
            PlayerGameController gameController = (PlayerGameController) activeController;
            gameController.stopCurrentAnimation();

            if (gameController.getExitButton() != null && gameController.getExitButton().getScene() != null) {
                alertOwnerStage = (Stage) gameController.getExitButton().getScene().getWindow();
            }

            System.out.println("Game ended...");
        }

        String title = "Game Over!";
        String header;
        String content;

        if (currentPlayerSession == null) {
            System.err.println("currentPlayerSession is null (handleGameEnd).");

            if (winner != null) {
                header = "Player " + winner.username + " has won the game!";
            } else {
                header = "The game has ended.";
            }
            content = "Game " + game.game_id + " has finished.";
        } else {
            if (winner != null && winner.player_id == currentPlayerSession.player_id) {
                header = "Congratulations, you won!";
                content = "You were the last player remaining in game " + game.game_id + ".";
                System.out.println("Current player (" + currentPlayerSession.username + ") IS THE WINNER.");
            } else if (winner != null) {
                header = "Player " + winner.username + " has won the game!";
                content = "Game " + game.game_id + " has concluded.";
            } else {
                header = "The game has ended.";
                content = "Game " + game.game_id + " finished with no winner declared by forfeit.";
                System.out.println("Game " + game.game_id + " ended with no winner.");
            }

            Alert gameEndAlert = new Alert(Alert.AlertType.INFORMATION);
            gameEndAlert.setTitle(title);
            gameEndAlert.setHeaderText(header);
            gameEndAlert.setContentText(content + "\nYou will now be returned to the homepage.");

            DialogPane dialogPane = gameEndAlert.getDialogPane();
            dialogPane.getStyleClass().add("custom-alert-dialog-pane"); // alert css

            if (alertOwnerStage != null && alertOwnerStage.isShowing()) {
                gameEndAlert.initOwner(alertOwnerStage);
            } else {
                System.out.println("Alert owner stage is null or not showing. Alert might appear detached or behind other windows.");

                if (primaryStage.isShowing()) {
                    System.out.println("Falling back to primaryStage as owner.");
                    gameEndAlert.initOwner(primaryStage);
                }
            }

            System.out.println("Showing game end alert...");
            gameEndAlert.showAndWait();
            System.out.println("Game end alert closed by user.");

            if (currentPlayerSession != null) {
                Stage currentStage = primaryStage;
                if (activeController instanceof PlayerGameController && ((PlayerGameController) activeController).getExitButton() != null) {
                    Node sourceNode = ((PlayerGameController) activeController).getExitButton();
                    if (sourceNode != null && sourceNode.getScene() != null) {
                        currentStage = (Stage) sourceNode.getScene().getWindow();
                    }
                }

                showPlayerHomepage(currentPlayerSession, currentStage);
            }
        }
    }

/*    public void updateLobbyTimer(int remainingTime) {
        if (activeController instanceof PlayerLobbyController) {
            PlayerLobbyController lobbyController = (PlayerLobbyController) activeController;
            lobbyController.updateLobbyTimer(remainingTime);
        }
    }
*/

    private void loadFonts() {
        try {
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-Regular.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-Bold.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-Light.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-Medium.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-Black.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-SemiBold.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Borel-Regular.ttf"), 12);
        } catch (Exception e) {
            System.err.println("Failed to load some fonts..." + e.getMessage());
        }
    }
}
