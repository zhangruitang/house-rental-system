package org.example.houserentalsystem.ui;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.example.houserentalsystem.WindowPolicy;
import java.util.Objects;
public final class Dialogs {
    private Dialogs() {
    }
    public static boolean confirm(Window owner, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        if (owner != null) {
            alert.initOwner(owner);
        }
        WindowPolicy.lock(alert);
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }
    public static void info(Window owner, String message) {
        show(Alert.AlertType.INFORMATION, owner, message);
    }
    public static void error(Window owner, String message) {
        show(Alert.AlertType.ERROR, owner, Objects.toString(message, "操作失败"));
    }
    private static void show(Alert.AlertType type, Window owner, String message) {
        Alert alert = new Alert(type, Objects.toString(message, ""), ButtonType.OK);
        if (owner != null) {
            alert.initOwner(owner);
        }
        WindowPolicy.lock(alert);
        alert.showAndWait();
    }
    public static Stage dialog(Window owner, String title, Parent root, int width, int height) {
        Stage dialog = new Stage();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setTitle(title);
        dialog.setScene(new Scene(root, width, height));
        WindowPolicy.lock(dialog);
        return dialog;
    }
}
