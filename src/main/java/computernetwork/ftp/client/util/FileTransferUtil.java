package computernetwork.ftp.client.util;

import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;

/**
 * Handles the raw byte transferring for binary downloads/uploads.
 */
public class FileTransferUtil {

    /**
     * Reads from input stream and writes to output stream using a byte buffer.
     * Requirement: Binary Mode Transfer (10 pts)
     */
    public static void streamBytes(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[4096];
        int bytesRead;
        // TODO: Create a while loop that reads from 'in' into 'buffer', and writes to 'out'.
        // TODO: Don't forget to flush() the output stream when done!
    }
}