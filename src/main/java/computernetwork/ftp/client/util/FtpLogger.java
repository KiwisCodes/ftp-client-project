package computernetwork.ftp.client.util;

/**
 * Utility to print communication to the console.
 * Vital for your Oral Defense to show TA Hùng how the protocol flows.
 */
public class FtpLogger {
    public static void logCommand(String command) {
        System.out.println("C->S: " + command.trim());
    }

    public static void logResponse(String response) {
        System.out.println("S->C: " + response.trim());
    }

    public static void logError(String error) {
        System.err.println("ERROR: " + error);
    }
}