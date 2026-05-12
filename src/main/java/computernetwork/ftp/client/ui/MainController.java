package computernetwork.ftp.client.ui;

import computernetwork.ftp.client.core.IFtpClient;
import computernetwork.ftp.client.core.RemoteFile;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;

public class MainController {

    // --- FXML UI Components ---
    @FXML private TextField txtHost;
    @FXML private TextField txtPort;
    @FXML private TextField txtUser;
    @FXML private PasswordField txtPass;
    @FXML private TextField txtCurrentPath;
    @FXML private ListView<RemoteFile> fileListView;
    @FXML private TextArea logArea;

    @FXML private Button btnConnect;
    @FXML private Button btnDisconnect;
    @FXML private Button btnRefresh;
    @FXML private Button btnUpDirectory;
    @FXML private Button btnDownload;
    @FXML private Button btnUpload;
    @FXML private Button btnDeleteFile;
    @FXML private Button btnMakeDir;
    @FXML private Button btnRemoveDir;
    @FXML private Button btnCd;
    @FXML private Button btnPwd;

    // This is the injected dependency
    private IFtpClient ftpClient;

    /**
     * This method is called by App.java to inject the FTP client service.
     */
    public void setFtpClient(IFtpClient ftpClient) {
        this.ftpClient = ftpClient;
    }

    /**
     * Called automatically by JavaFX after the FXML is loaded.
     */
    @FXML
    public void initialize() {
        log("Application UI Initialized.");

        // Requirement: Navigation (Handle double-click on folders)
        fileListView.setOnMouseClicked(event -> {
            RemoteFile selected = fileListView.getSelectionModel().getSelectedItem();
            if (selected == null) return;

            if (event.getClickCount() == 2 && selected.isDirectory()) {
                handleNavigateTo(selected.getName());
            }
        });
    }

    // --- Requirement: Connection & Login (15 Points) ---
    @FXML
    private void handleConnect() {
        String host = txtHost.getText().trim();
        String portStr = txtPort.getText().trim();
        String user = txtUser.getText().trim();
        String pass = txtPass.getText();

        if (host.isEmpty() || portStr.isEmpty()) {
            showAlert("Input Error", "Please provide a host and port.");
            return;
        }

        int port = Integer.parseInt(portStr);
        log("Attempting to connect to " + host + "...");
        setButtonsDisabled(true);

        AsyncTaskRunner.run(() -> {
            ftpClient.connect(host, port);
            ftpClient.login(user, pass);
        }, () -> {
            log("Connected and Logged in successfully!");
            setConnectedState(true);
            handleRefresh(); // Automatically list files after login
        });
    }

    @FXML
    private void handleDisconnect() {
        log("Disconnecting...");
        AsyncTaskRunner.run(() -> {
            ftpClient.disconnect();
        }, () -> {
            log("Disconnected from server.");
            setConnectedState(false);
            fileListView.getItems().clear();
            txtCurrentPath.clear();
        });
    }

    /**
     * Unified logic for navigating and refreshing.
     * Prevents race conditions by doing CWD, PWD, and LIST in sequence.
     */
    private void performNavigationAndRefresh(String targetFolder) {
//        setButtonsDisabled(true);

        AsyncTaskRunner.run(() -> {
            try {
                // 1. Change Directory if a target is provided
                if (targetFolder != null) {
                    ftpClient.changeWorkingDirectory(targetFolder);
                }

                // 2. Fetch fresh data from server
                String path = ftpClient.printWorkingDirectory();
                List<RemoteFile> files = ftpClient.listFiles();

                // 3. Update UI on Main Thread
                Platform.runLater(() -> {
                    txtCurrentPath.setText(path);
                    fileListView.setItems(FXCollections.observableArrayList(files));
                    log("Successfully synced with: " + path);
                    setButtonsDisabled(false);
                    setConnectedState(true);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    setConnectedState(true); // Re-enable UI so user can try again
                    showAlert("Protocol Error", e.getMessage());
                    log("Error: " + e.getMessage());
                });
            }
        }, null);
    }

    /**
     * Requirement: LIST (triggered by Refresh button or PWD button)
     */
    @FXML
    private void handleRefresh() {
        performNavigationAndRefresh(null);
    }

    /**
     * Requirement: CWD Manual (Typed path in Location field)
     */
    @FXML
    private void handleCdManual() {
        String path = txtCurrentPath.getText().trim();
        if (!path.isEmpty()) {
            handleNavigateTo(path);
        }
    }

    private void handleNavigateTo(String folderName) {
        log("Navigating to: " + folderName);
        performNavigationAndRefresh(folderName);
    }

    @FXML
    private void handleUpDirectory() {
        handleNavigateTo("..");
    }

    // --- Requirement: Download RETR (10 Points) ---
    @FXML
    private void handleDownload() {
        RemoteFile selected = fileListView.getSelectionModel().getSelectedItem();
        if (selected == null || selected.isDirectory()) {
            showAlert("Selection Error", "Please select a file to download.");
            return;
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Downloaded File");
        fileChooser.setInitialFileName(selected.getName());
        File saveDest = fileChooser.showSaveDialog(null);

        if (saveDest != null) {
            log("Downloading " + selected.getName() + "...");
            AsyncTaskRunner.run(() -> {
                ftpClient.downloadFile(selected.getName(), saveDest);
            }, () -> log("Download complete: " + saveDest.getAbsolutePath()));
        }
    }

    // --- Requirement: Upload STOR (10 Points) ---
    @FXML
    private void handleUpload() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select File to Upload");
        File selectedFile = fileChooser.showOpenDialog(null);

        if (selectedFile != null) {
            log("Uploading " + selectedFile.getName() + "...");
            AsyncTaskRunner.run(() -> {
                ftpClient.uploadFile(selectedFile, selectedFile.getName());
                handleRefresh();
            }, () -> log("Upload complete!"));
        }
    }

    // --- Requirement: Remote Operations DELE/MKD/RMD (5 Points) ---
    @FXML
    private void handleDeleteFile() {
        RemoteFile selected = fileListView.getSelectionModel().getSelectedItem();
        if (selected != null && !selected.isDirectory()) {
            log("Deleting file: " + selected.getName());
            AsyncTaskRunner.run(() -> {
                ftpClient.deleteFile(selected.getName());
                handleRefresh();
            }, () -> log("File deleted successfully."));
        } else {
            showAlert("Selection Error", "Please select a file to delete.");
        }
    }

    @FXML
    private void handleMakeDirectory() {
        TextInputDialog dialog = new TextInputDialog("NewFolder");
        dialog.setTitle("New Directory");
        dialog.setHeaderText("Enter directory name:");
        dialog.showAndWait().ifPresent(name -> {
            log("Creating directory: " + name);
            AsyncTaskRunner.run(() -> {
                ftpClient.makeDirectory(name);
                handleRefresh();
            }, () -> log("Directory created."));
        });
    }

    @FXML
    private void handleRemoveDirectory() {
        RemoteFile selected = fileListView.getSelectionModel().getSelectedItem();
        if (selected != null && selected.isDirectory()) {
            log("Removing directory: " + selected.getName());
            AsyncTaskRunner.run(() -> {
                ftpClient.removeDirectory(selected.getName());
                handleRefresh();
            }, () -> log("Directory removed."));
        } else {
            showAlert("Selection Error", "Please select a folder to delete.");
        }
    }

    // --- Helper Utilities ---

    private void log(String message) {
        Platform.runLater(() -> logArea.appendText("[" + java.time.LocalTime.now().withNano(0) + "] " + message + "\n"));
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void setConnectedState(boolean connected) {
        btnConnect.setDisable(connected);
        btnDisconnect.setDisable(!connected);
        btnRefresh.setDisable(!connected);
        btnUpDirectory.setDisable(!connected);
        btnDownload.setDisable(!connected);
        btnUpload.setDisable(!connected);
        btnDeleteFile.setDisable(!connected);
        btnMakeDir.setDisable(!connected);
        btnRemoveDir.setDisable(!connected);
        btnCd.setDisable(!connected);
        btnPwd.setDisable(!connected);
    }

    private void setButtonsDisabled(boolean disabled) {
        btnConnect.setDisable(disabled);
        btnDisconnect.setDisable(disabled);
        btnRefresh.setDisable(disabled);
        btnUpDirectory.setDisable(disabled);
        btnDownload.setDisable(disabled);
        btnUpload.setDisable(disabled);
        btnDeleteFile.setDisable(disabled);
        btnMakeDir.setDisable(disabled);
        btnRemoveDir.setDisable(disabled);
        btnCd.setDisable(disabled);
        btnPwd.setDisable(disabled);
    }
}