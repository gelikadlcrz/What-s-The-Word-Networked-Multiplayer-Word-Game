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

            WhatsTheWordServant whatsTheWordServant = new WhatsTheWordServant();

            //org.omg.CORBA.Object ref = rootPoa.servant_to_reference(whatsTheWordServant);
            // WhatsTheWord href = WhatsTheWordHelper.narrow(ref); // for later compiling

            org.omg.CORBA.Object objRef = orb.resolve_initial_references("WhatsTheWordService");

            NamingContextExt namingContextRef = NamingContextExtHelper.narrow(objRef);

            String name = "WhatsTheWord";
            NameComponent path[] = namingContextRef.to_name(name);
            // namingContextRef.rebind(path, href); // for later compiling

            System.out.println("What's The Word game server initialized...");

            orb.run();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
