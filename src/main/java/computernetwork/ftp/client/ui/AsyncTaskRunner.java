package computernetwork.ftp.client.ui;

import javafx.application.Platform;

/**
 * Utility to run networking code on a background thread so the GUI doesn't freeze.
 */
public class AsyncTaskRunner {

    public static void run(Runnable backgroundTask, Runnable onCompleteUIUpdate) {
        new Thread(() -> {
            try {
                // 1. Run the heavy network task (e.g., downloading a file)
                backgroundTask.run();

                // 2. Update the UI back on the JavaFX Main thread
                if (onCompleteUIUpdate != null) {
                    Platform.runLater(onCompleteUIUpdate);
                }
            } catch (Exception e) {
                // If it fails, print error and notify UI thread
                e.printStackTrace();
                Platform.runLater(() -> {
                    // TODO: Could show an error dialog here
                    System.out.println("Background task failed: " + e.getMessage());
                });
            }
        }).start();
    }
}
