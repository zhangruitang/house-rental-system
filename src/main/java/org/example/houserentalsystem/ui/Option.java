package org.example.houserentalsystem.ui;
import javafx.scene.control.ComboBox;
import java.util.List;
import java.util.Objects;
public record Option<T>(T value, String caption) {
    @Override
    public String toString() {
        return caption;
    }
    public static <T> void fill(ComboBox<Option<T>> box, List<T> values) {
        box.getItems().clear();
        box.getItems().add(new Option<>(null, "不限"));
        for (T value : values) {
            box.getItems().add(new Option<>(value, Objects.toString(value, "")));
        }
        box.getSelectionModel().selectFirst();
    }
    public static <T> T value(ComboBox<Option<T>> box) {
        Option<T> option = box.getValue();
        return option == null ? null : option.value();
    }
    public static <T> void select(ComboBox<Option<T>> box, T value) {
        for (int i = 0; i < box.getItems().size(); i++) {
            if (Objects.equals(box.getItems().get(i).value(), value)) {
                box.getSelectionModel().select(i);
                return;
            }
        }
        box.getSelectionModel().clearSelection();
    }
}
