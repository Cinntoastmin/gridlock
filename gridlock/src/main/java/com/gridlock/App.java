package com.gridlock;

import com.gridlock.controller.GameController;
import com.gridlock.model.GameState;
import com.gridlock.view.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX entry point for the Gridlock application.
 */
public final class App extends Application {
    private GameController controller;

    /**
     * Starts the JavaFX application and opens the main window.
     *
     * @param stage the primary stage supplied by JavaFX
     */
    @Override
    public void start(Stage stage) {
        GameState gameState = new GameState();
        MainView mainView = new MainView();
        controller = new GameController(gameState, mainView);

        stage.setTitle("Gridlock");
        stage.setMinWidth(850);
        stage.setMinHeight(650);
        stage.setScene(new Scene(mainView, 1000, 720));
        stage.show();
        controller.refresh();
    }

    /**
     * Stops the controller when the JavaFX application shuts down.
     */
    @Override
    public void stop() {
        if (controller != null) {
            controller.stop();
        }
    }

    /**
     * Launches the application.
     *
     * @param args command-line arguments passed to JavaFX
     */
    public static void main(String[] args) {
        launch(args);
    }
}
