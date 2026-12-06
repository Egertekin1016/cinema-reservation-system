package tr.edu.cinema;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import tr.edu.cinema.ui.LoginView;

public class MainApp extends Application {

    @Override
    public void start(Stage stage) {
        stage.setTitle("Sinema Film ve Rezervasyon Sistemi");
        stage.setMinWidth(900);
        stage.setMinHeight(640);

        stage.sceneProperty().addListener(
                (observable, oldScene, newScene) -> {
                    if (oldScene == null || newScene == null) {
                        return;
                    }

                    boolean wasMaximized = stage.isMaximized();
                    boolean wasFullScreen = stage.isFullScreen();
                    double previousWidth = stage.getWidth();
                    double previousHeight = stage.getHeight();
                    double previousX = stage.getX();
                    double previousY = stage.getY();

                    Platform.runLater(() -> {
                        if (wasFullScreen) {
                            stage.setFullScreen(true);
                        } else if (wasMaximized) {
                            stage.setMaximized(true);
                        } else {
                            stage.setFullScreen(false);
                            stage.setMaximized(false);
                            stage.setX(previousX);
                            stage.setY(previousY);
                            stage.setWidth(Math.max(previousWidth, 900));
                            stage.setHeight(Math.max(previousHeight, 640));
                        }
                    });
                }
        );

        LoginView loginView = new LoginView();
        Scene scene = new Scene(loginView, 1000, 640);

        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}