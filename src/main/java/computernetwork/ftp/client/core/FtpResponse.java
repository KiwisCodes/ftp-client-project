package computernetwork.ftp.client.core;

/**
 * Represents a parsed response from the FTP server.
 */
public class FtpResponse {
    private final int code;
    private final String message;

    public FtpResponse(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() { return code; }
    public String getMessage() { return message; }

    /** Helper to check if response is a positive completion (2xx codes) */
    public boolean isSuccess() {
        return code >= 200 && code < 300;
    }
}