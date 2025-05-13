import org.omg.CORBA.ORB;
import org.omg.CosNaming.NameComponent;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;
import org.omg.PortableServer.POA;
import org.omg.PortableServer.POAHelper;

public class WhatsTheWordServer {

    public static void main(String[] args) {
        try {
            ORB orb = ORB.init(args, null);

            POA rootPoa = POAHelper.narrow(orb.resolve_initial_references("RootPOA"));
            rootPoa.the_POAManager().activate();

            WhatsTheWordImpl whatsTheWordImpl = new WhatsTheWordImpl();
            PlayerServiceImpl playerServiceImpl = new PlayerService();
            AdminServiceImpl adminServiceImpl = new AdminService();

            org.omg.CORBA.Object whatsTheWordRef = rootPoa.servant_to_reference(whatsTheWordImpl);
            org.omg.CORBA.Object playerServiceRef = rootPoa.servant_to_reference(playerServiceImpl);
            org.omg.CORBA.Object adminServiceRef = rootPoa.servant_to_reference(adminServiceImpl);

            WhatsTheWord whatsTheWordHref = WhatsTheWordHelper.narrow(whatsTheWordRef);
            PlayerService playerServiceHref = PlayerServiceHelper.narrow(playerServiceRef);
            AdminService adminServiceHref = AdminServiceHelper.narrow(adminServiceRef);

            org.omg.CORBA.Object objRef = orb.resolve_initial_references("NameService");

            NamingContextExt namingContextRef = NamingContextExtHelper.narrow(objRef);

            String gameName = "WhatsTheWord";
            String playerServiceName = "PlayerService";
            String adminServiceName = "AdminService";

            NameComponent gamePath[] = namingContextRef.to_name(gameName);
            NameComponent playerServicePath[] = namingContextRef.to_name(playerServiceName);
            NameComponent adminServicePath[] = namingContextRef.to_name(adminServiceName);

            namingContextRef.rebind(gamePath, whatsTheWordHref); // for later compiling
            namingContextRef.rebind(playerServicePath, playerServiceHref);
            namingContextRef.rebind(adminServicePath, adminServiceHref);

            System.out.println("What's The Word game server initialized...");

            orb.run();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
