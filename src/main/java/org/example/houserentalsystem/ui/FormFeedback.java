package org.example.houserentalsystem.ui;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
public final class FormFeedback {
    private FormFeedback() {
    }
    public static BigDecimal positiveDecimal(String text, String label) {
        try {
            BigDecimal number = new BigDecimal(text);
            if (number.signum() <= 0) {
                throw new NumberFormatException();
            }
            return number;
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(label + "须填写大于 0 的数字");
        }
    }
    public static void show(Label messageLabel, Exception error, Map<String, Control> focusHints) {
        String message = Objects.toString(error.getMessage(), "保存失败，请检查输入");
        messageLabel.setText(message);
        PictureView.visible(messageLabel, true);
        if (focusHints != null) {
            for (Map.Entry<String, Control> hint : focusHints.entrySet()) {
                if (message.contains(hint.getKey()) && hint.getValue() != null) {
                    Control target = hint.getValue();
                    target.requestFocus();
                    if (target instanceof TextInputControl text) {
                        text.selectAll();
                    }
                    break;
                }
            }
        }
    }
}
