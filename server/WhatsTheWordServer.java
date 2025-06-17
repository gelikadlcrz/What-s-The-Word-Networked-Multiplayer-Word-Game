import common.services.admin.AdminService;
import common.services.admin.AdminServiceHelper;
import common.services.game.GameService;
import common.services.game.GameServiceHelper;
import common.services.player.PlayerService;
import common.services.player.PlayerServiceHelper;
import org.omg.CORBA.ORB;
import org.omg.CosNaming.NameComponent;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;
import org.omg.PortableServer.POA;
import org.omg.PortableServer.POAHelper;

// Helper classes
import servant.AdminServiceServant;
import servant.GameServiceServant;
import servant.PlayerServiceServant;

// 1. add to program arguments
// 2. run in terminal
// orbd -ORBInitialPort 1134 -ORBInitialHost <SERVER IP>
public class WhatsTheWordServer {

    public static void main(String[] args) {
        try {
            // create and initialize the ORB
            ORB orb = ORB.init(args, null);

            // get reference to rootpoa & activate the POAManager
            POA rootPoa = POAHelper.narrow(orb.resolve_initial_references("RootPOA"));
            rootPoa.the_POAManager().activate();

            // create servant service implementations and register it with the ORB
            PlayerServiceServant playerServiceImpl = new PlayerServiceServant();
            GameServiceServant gameServiceImpl = new GameServiceServant(playerServiceImpl);
            AdminServiceServant adminServiceImpl = new AdminServiceServant();

            playerServiceImpl.setGameService(gameServiceImpl);

            // get object reference from the servant (implementation classes)
            org.omg.CORBA.Object gameServiceRef = rootPoa.servant_to_reference(gameServiceImpl);
            org.omg.CORBA.Object playerServiceRef = rootPoa.servant_to_reference(playerServiceImpl);
            org.omg.CORBA.Object adminServiceRef = rootPoa.servant_to_reference(adminServiceImpl);

            // narrow references to proper service references
            GameService gameServiceHref = GameServiceHelper.narrow(gameServiceRef);
            PlayerService playerServiceHref = PlayerServiceHelper.narrow(playerServiceRef);
            AdminService adminServiceHref = AdminServiceHelper.narrow(adminServiceRef);

            // get the root naming context
            org.omg.CORBA.Object objRef = orb.resolve_initial_references("NameService");

            // Use NamingContextExt which is part of the Interoperable Naming Service (INS) specification.
            NamingContextExt namingContextRef = NamingContextExtHelper.narrow(objRef);

            // bind the Object Reference in Naming
            String gameServiceName = "GameService";
            NameComponent gameServicePath[] = namingContextRef.to_name(gameServiceName);
            namingContextRef.rebind(gameServicePath, gameServiceHref);

            String playerServiceName = "PlayerService";
            NameComponent playerServicePath[] = namingContextRef.to_name(playerServiceName);
            namingContextRef.rebind(playerServicePath, playerServiceHref);

            String adminServiceName = "AdminService";
            NameComponent adminServicePath[] = namingContextRef.to_name(adminServiceName);
            namingContextRef.rebind(adminServicePath, adminServiceHref);

            System.out.println("What's The Word game server initialized...");
            System.out.println("Registering services: GameService, PlayerService, AdminService");

            // wait for invocations from clients
            orb.run();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
