package computernetwork.ftp.client.parser;

import computernetwork.ftp.client.core.FtpResponse;
import java.io.BufferedReader;
import java.io.IOException;

/**
 * Requirement: Response parsing (including multiline) - 8 points.
 */
public class ResponseParser {

    public static FtpResponse readResponse(BufferedReader reader) throws IOException {
        String line = reader.readLine();

        if (line == null) {
            throw new IOException("Connection closed: No response from server.");
        }

        // 1. Extract the 3-digit status code.
        // We use substring(0, 3). No change needed here.
        int code = Integer.parseInt(line.substring(0, 3));
        StringBuilder fullMessage = new StringBuilder(line);

        // 2. Safely check for the hyphen (Multiline indicator)
        // We check length > 3 to prevent a crash if the server only sends "220"
        if (line.length() > 3 && line.charAt(3) == '-') {
            String endPrefix = code + " "; // Move this OUTSIDE the loop for efficiency

            while(true) {
                line = reader.readLine();
                if (line == null) break;

                fullMessage.append(System.lineSeparator()).append(line);

                // Requirement: Ends with the same 3 digits followed by a space
                if(line.startsWith(endPrefix)) {
                    break;
                }
            }
        }

        // Now returning the dynamic code, not a hardcoded 200!
        return new FtpResponse(code, fullMessage.toString());
    }
}