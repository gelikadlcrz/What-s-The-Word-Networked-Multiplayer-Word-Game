import callback.GameCallbackImpl;
import common.services.game.GameCallback;
import common.services.game.GameCallbackHelper;
import org.omg.CORBA.ORB;
import org.omg.CORBA.ORBPackage.InvalidName;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;
import org.omg.PortableServer.POA;
import org.omg.PortableServer.POAHelper;
import org.omg.PortableServer.POAManagerPackage.AdapterInactive;
import org.omg.PortableServer.POAPackage.ServantNotActive;
import org.omg.PortableServer.POAPackage.WrongPolicy;

/**
 * Initialize CORBA ORB before launching landing page
 */
public class WhatsTheWordApplication {

    // initializeOrb()
    public void initializeORB() throws InvalidName, AdapterInactive, WrongPolicy, ServantNotActive {
        ORB orb = ORB.init();

        org.omg.CORBA.Object objectRef = orb.resolve_initial_references("NameService");
        NamingContextExt namingContextRef = NamingContextExtHelper.narrow(objectRef);

        POA rootPOA = POAHelper.narrow(orb.resolve_initial_references("RootPOA"));
        rootPOA.the_POAManager().activate();

        GameCallbackImpl callbackServant = new GameCallbackImpl();
        org.omg.CORBA.Object callbackCORBARef = rootPOA.servant_to_reference(callbackServant);
        GameCallback gameCallback = GameCallbackHelper.narrow(callbackCORBARef);
    }

    // javafx start() method?

}
