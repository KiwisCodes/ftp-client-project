package computernetwork.ftp.client.core;

import java.io.File;
import java.util.List;

/**
 * Interface defining all required FTP operations per the grading rubric.
 */
public interface IFtpClient {
    void connect(String host, int port) throws FtpException;
    void login(String username, String password) throws FtpException;
    void disconnect() throws FtpException;

    String printWorkingDirectory() throws FtpException;
    void changeWorkingDirectory(String path) throws FtpException;
    List<RemoteFile> listFiles() throws FtpException;

    void downloadFile(String remotePath, File localDestination) throws FtpException;
    void uploadFile(File localFile, String remoteDestination) throws FtpException;

    void deleteFile(String path) throws FtpException;
    void makeDirectory(String path) throws FtpException;
    void removeDirectory(String path) throws FtpException;
}
