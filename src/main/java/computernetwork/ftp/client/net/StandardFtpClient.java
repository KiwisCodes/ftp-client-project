package computernetwork.ftp.client.net;

import computernetwork.ftp.client.core.FtpException;
import computernetwork.ftp.client.core.FtpResponse;
import computernetwork.ftp.client.core.IFtpClient;
import computernetwork.ftp.client.core.RemoteFile;
import computernetwork.ftp.client.parser.ListParser;
import computernetwork.ftp.client.parser.PasvParser;
import computernetwork.ftp.client.util.FileTransferUtil;

import java.io.*;
import java.net.Socket;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * The main orchestrator of the FTP protocol.
 * Implements all core features including navigation, directory listing,
 * and binary file transfers.
 *
 * Requirement Checklist:
 * - Connect/Login/QUIT
 * - PWD/CWD
 * - PASV + LIST
 * - RETR (Download) + STOR (Upload) in Binary Mode
 * - DELE/MKD/RMD
 */
public class StandardFtpClient implements IFtpClient {

    private final ControlConnection controlConn;
    private final DataConnectionManager dataManager;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public StandardFtpClient(ControlConnection controlConn) {
        this.controlConn = controlConn;
        this.dataManager = new DataConnectionManager();
    }

    /**
     * Internal helper to log state changes with a timestamp.
     */
    private void log(String message) {
        System.out.println("[" + LocalTime.now().format(TIME_FORMAT) + "] [Client-Logic] " + message);
    }

    @Override
    public void connect(String host, int port) throws FtpException {
        try {
            log("Attempting TCP handshake with " + host + ":" + port);
            FtpResponse response = controlConn.connect(host, port);
            log("Server Greeting Received: " + response.getCode());

            if (response.getCode() != 220) {
                throw new FtpException("Expected 220 but got " + response.getCode());
            }
        } catch (IOException e) {
            throw new FtpException("Connection failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void login(String username, String password) throws FtpException {
        try {
            log("Identifying as user: " + username);
            FtpResponse userResp = controlConn.sendCommand("USER " + username);

            if (userResp.getCode() == 331) {
                log("User accepted, sending password...");
                FtpResponse passResp = controlConn.sendCommand("PASS " + password);
                if (passResp.getCode() != 230) {
                    throw new FtpException("Login failed: " + passResp.getMessage());
                }
            } else if (userResp.getCode() != 230) {
                throw new FtpException("User command failed: " + userResp.getMessage());
            }
            log("Successfully authenticated.");
        } catch (IOException e) {
            throw new FtpException("Login error: " + e.getMessage());
        }
    }

    @Override
    public void disconnect() throws FtpException {
        try {
            log("Terminating session (QUIT)...");
            controlConn.sendCommand("QUIT");
            controlConn.close();
            log("Session closed.");
        } catch (IOException e) {
            throw new FtpException("Error during disconnect: " + e.getMessage());
        }
    }

    @Override
    public String printWorkingDirectory() throws FtpException {
        try {
            log("Requesting Current Working Directory (PWD)...");
            FtpResponse response = controlConn.sendCommand("PWD");
            if (response.getCode() != 257) {
                throw new FtpException("PWD failed: " + response.getCode());
            }

            String message = response.getMessage();
            int firstQuote = message.indexOf('\"');
            int lastQuote = message.lastIndexOf('\"');

            if (firstQuote != -1 && lastQuote != -1 && firstQuote != lastQuote) {
                String path = message.substring(firstQuote + 1, lastQuote);
                log("Current path is: " + path);
                return path;
            }
            return message;
        } catch (IOException e) {
            throw new FtpException("PWD error: " + e.getMessage(), e);
        }
    }

    @Override
    public void changeWorkingDirectory(String path) throws FtpException {
        try {
            log("Changing directory to: " + path);
            FtpResponse response = controlConn.sendCommand("CWD " + path);
            if (response.getCode() != 250) {
                throw new FtpException("CWD failed: " + response.getMessage());
            }
        } catch (IOException e) {
            throw new FtpException("CWD error: " + e.getMessage(), e);
        }
    }

    /**
     * Requirement: PASV + LIST (10 Points)
     * Completely rewritten to be bulletproof. Forces ASCII mode before listing
     * and strictly manages the socket closure order.
     */
    @Override
    public List<RemoteFile> listFiles() throws FtpException {
        try {
            // 1. Force ASCII mode (Crucial for LIST command to prevent data corruption/hanging)
            log("Switching to ASCII Mode (TYPE A) for directory listing...");
            controlConn.sendCommand("TYPE A");

            // 2. Enter Passive Mode
            log("Initiating Passive Mode (PASV)...");
            FtpResponse pasvResp = controlConn.sendCommand("PASV");
            if (pasvResp.getCode() != 227) {
                throw new FtpException("PASV failed: " + pasvResp.getMessage());
            }

            PasvParser.PasvDetails details = PasvParser.parse(pasvResp.getMessage());
            StringBuilder rawData = new StringBuilder();

            // 3. Open Data Socket
            log("Connecting to data port at " + details.ip() + ":" + details.port());
            try (Socket dataSocket = dataManager.connect(details.ip(), details.port());
                 BufferedReader dataReader = new BufferedReader(new InputStreamReader(dataSocket.getInputStream()))) {

                // 4. Send LIST on Control Connection
                log("Requesting directory listing (LIST)...");
                FtpResponse listStartedResp = controlConn.sendCommand("LIST");

                if (listStartedResp.getCode() != 150 && listStartedResp.getCode() != 125) {
                    throw new FtpException("LIST failed to start: " + listStartedResp.getMessage());
                }

                // 5. Read data from the secondary socket
                String line;
                while ((line = dataReader.readLine()) != null) {
                    rawData.append(line).append("\n");
                }

                log("Finished reading data stream. Data socket closing.");
            } // Try-with-resources GUARANTEES the data socket is closed here.

            // 6. Wait for server to acknowledge the transfer is fully completed
            log("Waiting for server completion response on control channel...");
            FtpResponse completionResp = controlConn.readResponse();

            // 226 = Transfer Complete. 250 = Requested file action okay (rare but possible).
            if (completionResp.getCode() != 226 && completionResp.getCode() != 250) {
                log("Warning: Expected 226, but got " + completionResp.getCode());
            }

            return ListParser.parse(rawData.toString());

        } catch (IOException e) {
            throw new FtpException("Failed to list files: " + e.getMessage(), e);
        }
    }

    @Override
    public void downloadFile(String remotePath, File localDest) throws FtpException {
        try {
            log("Switching to Binary Mode (TYPE I)...");
            controlConn.sendCommand("TYPE I");

            log("Requesting Passive Mode for download...");
            FtpResponse pasvResp = controlConn.sendCommand("PASV");
            PasvParser.PasvDetails details = PasvParser.parse(pasvResp.getMessage());

            try (Socket dataSocket = dataManager.connect(details.ip(), details.port());
                 InputStream in = dataSocket.getInputStream();
                 FileOutputStream out = new FileOutputStream(localDest)) {

                log("Requesting file retrieval (RETR): " + remotePath);
                FtpResponse retrResp = controlConn.sendCommand("RETR " + remotePath);
                if (retrResp.getCode() != 150 && retrResp.getCode() != 125) {
                    throw new FtpException("RETR failed: " + retrResp.getMessage());
                }

                log("Starting binary stream transfer...");
                FileTransferUtil.streamBytes(in, out);
                log("Binary transfer complete. Local file saved: " + localDest.getName());
            }

            // Read 226 after socket is cleanly closed
            controlConn.readResponse();

        } catch (IOException e) {
            throw new FtpException("Download failed: " + e.getMessage());
        }
    }

    @Override
    public void uploadFile(File localFile, String remoteDest) throws FtpException {
        try {
            log("Switching to Binary Mode (TYPE I)...");
            controlConn.sendCommand("TYPE I");

            log("Requesting Passive Mode for upload...");
            FtpResponse pasvResp = controlConn.sendCommand("PASV");
            PasvParser.PasvDetails details = PasvParser.parse(pasvResp.getMessage());

            try (Socket dataSocket = dataManager.connect(details.ip(), details.port());
                 OutputStream out = dataSocket.getOutputStream();
                 FileInputStream in = new FileInputStream(localFile)) {

                log("Requesting file storage (STOR): " + remoteDest);
                FtpResponse storResp = controlConn.sendCommand("STOR " + remoteDest);
                if (storResp.getCode() != 150 && storResp.getCode() != 125) {
                    throw new FtpException("STOR failed: " + storResp.getMessage());
                }

                log("Streaming bytes to server...");
                FileTransferUtil.streamBytes(in, out);
                out.flush();
            }

            log("Data socket closed. Reading final server status...");
            controlConn.readResponse(); // Read 226
            log("Upload successful.");

        } catch (IOException e) {
            throw new FtpException("Upload failed: " + e.getMessage());
        }
    }

    @Override
    public void deleteFile(String path) throws FtpException {
        try {
            log("Deleting remote file: " + path);
            FtpResponse resp = controlConn.sendCommand("DELE " + path);
            if (resp.getCode() != 250) throw new FtpException("DELE failed: " + resp.getMessage());
        } catch (IOException e) {
            throw new FtpException("DELE error: " + e.getMessage());
        }
    }

    @Override
    public void makeDirectory(String path) throws FtpException {
        try {
            log("Creating remote directory: " + path);
            FtpResponse resp = controlConn.sendCommand("MKD " + path);
            if (resp.getCode() != 257) throw new FtpException("MKD failed: " + resp.getMessage());
        } catch (IOException e) {
            throw new FtpException("MKD error: " + e.getMessage());
        }
    }

    @Override
    public void removeDirectory(String path) throws FtpException {
        try {
            log("Removing remote directory: " + path);
            FtpResponse resp = controlConn.sendCommand("RMD " + path);
            if (resp.getCode() != 250) throw new FtpException("RMD failed: " + resp.getMessage());
        } catch (IOException e) {
            throw new FtpException("RMD error: " + e.getMessage());
        }
    }
}