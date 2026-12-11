package org.example.houserentalsystem;
import javafx.scene.control.Dialog;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
public final class WindowPolicy {
    private WindowPolicy() {
    }
    public static void lock(Stage stage) {
        if (stage.getProperties().putIfAbsent("fixedWindow", Boolean.TRUE) != null) {
            return;
        }
        stage.setResizable(false);
        stage.setMaximized(false);
        stage.setFullScreen(false);
        stage.maximizedProperty().addListener((observable, before, maximized) -> {
            if (maximized) {
                stage.setMaximized(false);
            }
        });
        stage.fullScreenProperty().addListener((observable, before, fullScreen) -> {
            if (fullScreen) {
                stage.setFullScreen(false);
            }
        });
        stage.addEventHandler(WindowEvent.WINDOW_SHOWN, event -> fixSize(stage));
        if (stage.isShowing()) {
            fixSize(stage);
        }
    }
    private static void fixSize(Stage stage) {
        stage.setMinWidth(stage.getWidth());
        stage.setMaxWidth(stage.getWidth());
        stage.setMinHeight(stage.getHeight());
        stage.setMaxHeight(stage.getHeight());
    }
    public static void lock(Dialog<?> dialog) {
        dialog.setResizable(false);
        dialog.setOnShown(event -> {
            if (dialog.getDialogPane().getScene().getWindow() instanceof Stage stage) {
                lock(stage);
            }
        });
    }
}
