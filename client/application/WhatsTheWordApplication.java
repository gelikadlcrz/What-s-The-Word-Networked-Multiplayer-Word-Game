package application;

import callback.GameCallbackImpl;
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
import player.controller.PlayerLogInController;

import java.util.Properties;

public class WhatsTheWordApplication extends Application {

    private ORB orb;
    private NamingContextExt namingContextRef;
    private GameCallback gameCallback;
    private GameService gameService;
    private PlayerService playerService;
    private AdminService adminService;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void init() {
        try {
            initializeORB();
            lookupServices();
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-Regular.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-Bold.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-Light.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-Medium.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-Black.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Poppins-SemiBold.ttf"), 12);
            Font.loadFont(getClass().getResourceAsStream("/assets/fonts/Borel-Regular.ttf"), 12);
        } catch (Exception e) {
            System.err.println("Error during ORB initialization:" + e.getMessage());
            Platform.exit();
        }
    }

    public void initializeORB() throws InvalidName, AdapterInactive, WrongPolicy, ServantNotActive {
        Properties props = new Properties();
        props.put("org.omg.CORBA.ORBInitialPort", "900");
        props.put("org.omg.CORBA.ORBInitialHost", "localhost");

        orb = ORB.init(new String[]{}, props);

        POA rootPOA = POAHelper.narrow(orb.resolve_initial_references("RootPOA"));
        rootPOA.the_POAManager().activate();

        org.omg.CORBA.Object objRef = orb.resolve_initial_references("NameService");
        namingContextRef = NamingContextExtHelper.narrow(objRef);

        GameCallbackImpl callbackServant = new GameCallbackImpl();
        org.omg.CORBA.Object callbackRef = rootPOA.servant_to_reference(callbackServant);
        gameCallback = GameCallbackHelper.narrow(callbackRef);

        // recommended for javafx implementation?
        Thread orbThread = new Thread(() -> orb.run());
        orbThread.setDaemon(true);
        orbThread.start();
    }

    private void lookupServices() throws NotFound, CannotProceed, org.omg.CosNaming.NamingContextPackage.InvalidName {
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
    }

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/player/PlayerLogIn.fxml"));
        Parent root = loader.load();

        PlayerLogInController controller = loader.getController();
        controller.setApplication(this);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/styles/Player.css").toExternalForm());
        stage.setTitle("What's The Word?");
        stage.setResizable(false);
        stage.setMinWidth(900);
        stage.setMinHeight(600);
        stage.setScene(scene);
        stage.show();
    }

    // Getters for services since lookup is initialized on this class
    // para mga eto gagamitin as long as kasama itong application class na constructor sa controllers
    // REFER TO PlayerLoginController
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

}
