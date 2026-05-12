package computernetwork.ftp.client.core;

/**
 * Model representing a single file or directory parsed from a LIST command.
 */
public class RemoteFile {
    private final String name;
    private final boolean isDirectory;
    private final long size;
    private final String date;

    public RemoteFile(String name, boolean isDirectory, long size, String date) {
        this.name = name;
        this.isDirectory = isDirectory;
        this.size = size;
        this.date = date;
    }

    // Getters
    public String getName() { return name; }
    public boolean isDirectory() { return isDirectory; }
    public long getSize() { return size; }
    public String getDate() { return date; }

    @Override
    public String toString() {
        return (isDirectory ? "[DIR] " : "[FILE] ") + name + " (" + size + " bytes)";
    }
}