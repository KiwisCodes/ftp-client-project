package computernetwork.ftp.client.parser;

import computernetwork.ftp.client.core.RemoteFile;
import java.util.ArrayList;
import java.util.List;

/**
 * Responsibility: Convert raw FTP LIST text into RemoteFile objects.
 */
public class ListParser {
    public static List<RemoteFile> parse(String rawData) {
        List<RemoteFile> files = new ArrayList<>();
        String[] lines = rawData.split("\\r?\\n");

        for (String line : lines) {
            if (line.trim().isEmpty()) continue;

            // Basic Unix-style parsing: drwxr-xr-x ... filename
            boolean isDir = line.startsWith("d");
            String[] parts = line.split("\\s+");

            if (parts.length >= 9) {
                long size = Long.parseLong(parts[4]);
                String date = parts[5] + " " + parts[6] + " " + parts[7];
                // Filenames can contain spaces
                StringBuilder name = new StringBuilder();
                for (int i = 8; i < parts.length; i++) {
                    name.append(parts[i]).append(i == parts.length - 1 ? "" : " ");
                }
                files.add(new RemoteFile(name.toString(), isDir, size, date));
            }
        }
        return files;
    }
}