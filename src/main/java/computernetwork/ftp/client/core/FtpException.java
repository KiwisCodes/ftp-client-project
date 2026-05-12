package computernetwork.ftp.client.core;

/**
 * Custom runtime exception to handle FTP protocol and networking errors cleanly.
 */
public class FtpException extends RuntimeException {
    public FtpException(String message) {
        super(message);
    }

    public FtpException(String message, Throwable cause) {
        super(message, cause);
    }
}
