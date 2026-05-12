package computernetwork.ftp.client.parser;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses the PASV response: 227 Entering Passive Mode (h1,h2,h3,h4,p1,p2).
 */
public class PasvParser {
    /**
     * Extracts IP and calculates Port: (p1 * 256) + p2.
     */
    public static PasvDetails parse(String response) throws IOException {
        Pattern pattern = Pattern.compile("\\((.*?)\\)");
        Matcher matcher = pattern.matcher(response);

        if (matcher.find()) {
            String[] parts = matcher.group(1).split(",");
            String ip = parts[0] + "." + parts[1] + "." + parts[2] + "." + parts[3];
            int port = (Integer.parseInt(parts[4]) * 256) + Integer.parseInt(parts[5]);
            return new PasvDetails(ip, port);
        }
        throw new IOException("Failed to parse PASV response: " + response);
    }

    public record PasvDetails(String ip, int port) {}
}