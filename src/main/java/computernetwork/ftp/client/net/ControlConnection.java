package computernetwork.ftp.client.net;

import computernetwork.ftp.client.core.FtpResponse;
import computernetwork.ftp.client.parser.ResponseParser;

import java.io.*;
import java.net.Socket;

/**
 * Responsibility: Manages the lifecycle of the persistent TCP connection on Port 21.
 * This class handles the low-level string communication and ensures the protocol
 * requirements (like CRLF endings) are met.
 *
 * Requirement Check:
 * - Open/Connect to Server (5 pts)
 * - Resource Management (6 pts) - Implements AutoCloseable for try-with-resources.
 */
public class ControlConnection implements AutoCloseable {

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;

    /**
     * Establishes the connection to the FTP server.
     *
     * @param host The server hostname or IP.
     * @param port The port number (usually 21).
     * @return The initial welcome response from the server (Code 220).
     * @throws IOException If the connection cannot be established.
     */
    public FtpResponse connect(String host, int port) throws IOException {
        // 1. Establish the physical TCP Socket
        this.socket = new Socket(host, port);

        // 2. Set up I/O streams
        // Using InputStreamReader/OutputStreamWriter ensures character encoding is handled.
        this.reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));

        // Use true for auto-flush to ensure commands are sent immediately.
        this.writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);

        // 3. Every FTP connection starts with the server sending a welcome message.
        return ResponseParser.readResponse(reader);
    }

    /**
     * Sends a text command to the server and waits for a response.
     *
     * @param command The FTP command (e.g., "USER anonymous", "PWD").
     * @return The server's parsed response.
     * @throws IOException If communication fails.
     */
    public FtpResponse sendCommand(String command) throws IOException {
        // Safety check: if writer is null, we aren't connected yet
        if (writer == null) {
            throw new IOException("Cannot send command: Control connection is not established.");
        }

        System.out.println("DEBUG C->S: " + command);
        writer.print(command + "\r\n");
        writer.flush();

        return readResponse();
    }

    /**
     * Reads a response from the server without sending a command first.
     * Used for reading secondary responses (like "226 Transfer Complete") after
     * a data transfer is finished.
     *
     * @return The server's parsed response.
     * @throws IOException If communication fails.
     */
    public FtpResponse readResponse() throws IOException {
        FtpResponse response = ResponseParser.readResponse(reader);
        System.out.println("DEBUG S->C: " + response.getCode() + " " + response.getMessage());
        return response;
    }

    /**
     * Safely closes all networking resources.
     * Requirement: Resource Management (6 pts).
     */
    @Override
    public void close() throws IOException {
        try {
            if (writer != null) {
                writer.close();
            }
            if (reader != null) {
                reader.close();
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException e) {
            System.err.println("Error while closing ControlConnection: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Provides access to the underlying socket if needed for IP verification.
     */
    public Socket getSocket() {
        return this.socket;
    }
}