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
import javafx.scene.Parent;
import javafx.scene.Scene;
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
import player.controller.PlayerHomepageController;
import player.controller.PlayerLobbyController;
import player.controller.PlayerLogInController;

import java.io.IOException;
import java.util.Properties;

// TODO Executable class too bloated, should be fine for now
public class WhatsTheWordApplication extends Application {

    private ORB orb;
    private NamingContextExt namingContextRef;

    private GameCallback gameCallback;
    private GameCallbackImpl gameCallbackImpl;


    private GameService gameService;
    private PlayerService playerService;
    private AdminService adminService;

    private Stage primaryStage;
    private PlayerModel currentPlayerSession;
    private Object activeController;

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
                javafx.scene.control.Alert alert = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR);
                alert.setTitle("Initialization Error");
                alert.setHeaderText("Application failed to start.");
                alert.setContentText("Could not initialize ORB or connect to services: " + e.getMessage());
                alert.showAndWait();
                Platform.exit();
                System.exit(1);
            });

            throw e;
        }
    }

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

    public void initializeORBAndServices() throws InvalidName, AdapterInactive, WrongPolicy, ServantNotActive, org.omg.CosNaming.NamingContextPackage.InvalidName, CannotProceed, NotFound {
        Properties props = new Properties();
        props.put("org.omg.CORBA.ORBInitialPort", "900");
        props.put("org.omg.CORBA.ORBInitialHost", "localhost");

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

    private void setActiveController(Object controller) {
        this.activeController = controller;
    }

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

    // TODO cleanup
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

    // TODO To be implemented once game UI is finished
    public void showPlayerGameScreen(GameModel gameDetails) { // currentPlayerSession is used internally

    }

    // GETTERS FOR SERVICES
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

    // TODO CALLBACK HANDLER METHODS

    /**
     * Handler method for lobby timeout error.
     * @param errorMessage
     */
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

    public void updateLobbyTimer(int remainingTime) {
        if (activeController instanceof PlayerLobbyController) {
            PlayerLobbyController lobbyController = (PlayerLobbyController) activeController;
            lobbyController.updateLobbyTimer(remainingTime);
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
}
