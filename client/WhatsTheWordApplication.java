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

import java.util.Properties;

import static javafx.application.Application.launch;

/**
 * Initialize CORBA ORB before launching landing page
 */
public class WhatsTheWordApplication extends Application {

    private ORB orb;
    private NamingContextExt namingContextRef;
    private GameCallback gameCallback;
    private GameService gameService;
    private PlayerService playerService;
    private AdminService adminService;
    private Thread orbThread;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void init() {
        try {
            initializeORB();
            lookupServices();
        } catch (Exception e) {
            System.err.println("Error during ORB initialization:");
            e.printStackTrace();
            Platform.exit();
        }
    }

    public void initializeORB() throws InvalidName, AdapterInactive, WrongPolicy, ServantNotActive {
        // Set ORB properties - use the same port as the server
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

        // Start ORB in a separate thread
        orbThread = new Thread(() -> orb.run());
        orbThread.setDaemon(true); // Set as daemon so it doesn't prevent JVM shutdown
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
        // Launch login?
    }

    // Getters for services since lookup is initialized on this class
    // para mga eto gagamitin as long as kasama itong application class na constructor sa controllers
    /*
    * ex:
    * public Player________Controller (WhatsTehWordApplication application) {
    *   this.application = application;
    *   this.gameService (or kung ano mang service gagamitin) = app.getEitherOfTheServicesBelow
    * }
    * */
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
