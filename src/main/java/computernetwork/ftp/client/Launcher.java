package computernetwork.ftp.client;

/**
 * This is a wrapper class to trick Java into loading the JavaFX libraries
 * from Maven properly when using the IDE's Play button.
 */
public class Launcher {
    public static void main(String[] args) {
        // Force Java to use IPv4. This speeds up networking significantly on Mac.
        System.setProperty("java.net.preferIPv4Stack" , "true");

        App.main(args);
    }
}