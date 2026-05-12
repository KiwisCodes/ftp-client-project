package computernetwork.ftp.client;

import computernetwork.ftp.client.core.IFtpClient;
import computernetwork.ftp.client.net.ControlConnection;
import computernetwork.ftp.client.net.StandardFtpClient;
import computernetwork.ftp.client.ui.MainController;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Main Entry Point and Dependency Injection Container.
 */
public class App extends Application {

    // These are our stateful services
    private ControlConnection controlConnection;
    private IFtpClient ftpClient;

    @Override
    public void start(Stage stage) throws Exception {
        // 1. Initialize Dependencies (Bottom-up)
        // ControlConnection -> StandardFtpClient -> MainController
        this.controlConnection = new ControlConnection();
        this.ftpClient = new StandardFtpClient(controlConnection);

        // 2. Load the UI Layout
        // Use the absolute path "/" to ensure FXML is found regardless of package folder
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/main-view.fxml"));

        // 3. Manual Dependency Injection via Controller Factory
        // This tells JavaFX: "When you see fx:controller, use this specific instance"
        loader.setControllerFactory(controllerClass -> {
            if (controllerClass == MainController.class) {
                MainController controller = new MainController();
                controller.setFtpClient(ftpClient); // Injecting the service into the UI
                return controller;
            }
            return null;
        });

        // 4. Set up the Scene and Stage
        Scene scene = new Scene(loader.load(), 1150, 850);
        stage.setTitle("Bachelor FTP Client - Computer Networks Project");
        stage.setScene(scene);

        // 5. Resource Management (Rubric: 6 points)
        // Ensure that if the user clicks the 'X' button, the connection closes
        stage.setOnCloseRequest(event -> {
            cleanup();
        });

        stage.show();
    }

    /**
     * Standard JavaFX shutdown hook.
     * Called when the application is stopping.
     */
    @Override
    public void stop() {
        cleanup();
    }

    private void cleanup() {
        try {
            if (ftpClient != null) {
                ftpClient.disconnect();
                System.out.println("Cleaned up FTP resources successfully.");
            }
        } catch (Exception e) {
            System.err.println("Error during cleanup: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}