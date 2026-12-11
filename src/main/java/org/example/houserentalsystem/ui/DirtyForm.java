package org.example.houserentalsystem.ui;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextInputControl;
import org.example.houserentalsystem.AppSession;
public final class DirtyForm {
    private DirtyForm() {
    }
    public static void watch(Parent root, AppSession session) {
        session.clearDirty();
        walk(root, node -> {
            if (node instanceof TextInputControl text && text.isEditable()) {
                text.textProperty().addListener((o, before, after) -> session.markDirty());
            } else if (node instanceof DatePicker picker) {
                picker.valueProperty().addListener((o, before, after) -> session.markDirty());
            } else if (node instanceof ComboBox<?> box) {
                box.valueProperty().addListener((o, before, after) -> session.markDirty());
            } else if (node instanceof CheckBox box) {
                box.selectedProperty().addListener((o, before, after) -> session.markDirty());
            }
        });
    }
    private static void walk(Node node, java.util.function.Consumer<Node> visitor) {
        visitor.accept(node);
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                walk(child, visitor);
            }
        }
    }
}
