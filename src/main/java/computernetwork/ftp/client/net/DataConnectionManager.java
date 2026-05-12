package computernetwork.ftp.client.net;

import java.io.IOException;
import java.net.Socket;

/**
 * Manages the data socket for PASV operations.
 * Separation of Concerns: ControlConnection handles text, this handles data.
 */
public class DataConnectionManager {
    public Socket connect(String ip, int port) throws IOException {
        Socket socket = new Socket(ip, port);
        // Set a timeout so a hanging data transfer doesn't freeze the app
        socket.setSoTimeout(5000);
        return socket;
    }
}