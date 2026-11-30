package org.example.houserentalsystem.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TableColumn;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.util.Optional;
import java.util.function.Function;

/** 通用界面工具：提示框、表格列绑定、数字格式。 */
public final class Ui {

    private Ui() {
    }

    public static void info(Window owner, String message) {
        alert(owner, Alert.AlertType.INFORMATION, "提示", message);
    }

    public static void error(Window owner, String message) {
        alert(owner, Alert.AlertType.ERROR, "提示", message);
    }

    public static void warn(Window owner, String message) {
        alert(owner, Alert.AlertType.WARNING, "提示", message);
    }

    public static boolean confirm(Window owner, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        alert.setHeaderText(null);
        alert.setTitle("请确认");
        if (owner != null) {
            alert.initOwner(owner);
        }
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    private static void alert(Window owner, Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.setTitle(title);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.showAndWait();
    }

    /** 只读文本列绑定，避免使用反射式的 PropertyValueFactory。 */
    @SuppressWarnings("unchecked")
    public static <S> void text(TableColumn<S, ?> column, Function<S, String> getter) {
        TableColumn<S, String> target = (TableColumn<S, String>) column;
        target.setCellValueFactory(data -> new javafx.beans.property.ReadOnlyStringWrapper(
                getter.apply(data.getValue())));
        target.setCellFactory(TextFieldTableCell.forTableColumn());
    }

    @SuppressWarnings("unchecked")
    public static <S> void number(TableColumn<S, ?> column, Function<S, String> getter) {
        TableColumn<S, String> target = (TableColumn<S, String>) column;
        target.setCellValueFactory(data -> new javafx.beans.property.ReadOnlyStringWrapper(
                getter.apply(data.getValue())));
    }

    public static StringConverter<Integer> integerConverter() {
        return new StringConverter<>() {
            @Override
            public String toString(Integer value) {
                return value == null ? "" : value.toString();
            }

            @Override
            public Integer fromString(String string) {
                try {
                    return string == null || string.isBlank() ? null : Integer.valueOf(string.trim());
                } catch (NumberFormatException ex) {
                    return null;
                }
            }
        };
    }
}