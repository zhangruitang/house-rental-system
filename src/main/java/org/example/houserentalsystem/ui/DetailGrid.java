package org.example.houserentalsystem.ui;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
public final class DetailGrid {
    private DetailGrid() {
    }
    public static void fill(GridPane grid, String fullText) {
        List<String> fields = new ArrayList<>();
        if (fullText != null && !fullText.isBlank()) {
            for (String line : fullText.split("\n", -1)) {
                if (!fields.isEmpty() && line.indexOf('：') < 0) {
                    fields.set(fields.size() - 1, fields.get(fields.size() - 1) + "\n" + line);
                } else {
                    fields.add(line);
                }
            }
        }
        String[] lines = fields.toArray(String[]::new);
        String gridId = grid.getId();
        int capacity = 0;
        while (find(grid, gridId + "Key" + capacity) != null) {
            capacity++;
        }
        int columns = grid.getUserData() instanceof String count ? Integer.parseInt(count) : 1;
        int row = 0;
        int column = 0;
        for (int i = 0; i < capacity; i++) {
            Label key = (Label) find(grid, gridId + "Key" + i);
            Label value = (Label) find(grid, gridId + "Value" + i);
            boolean present = i < lines.length;
            PictureView.visible(key, present);
            PictureView.visible(value, present);
            VBox cell = (VBox) find(grid, gridId + "Cell" + i);
            if (cell != null) {
                PictureView.visible(cell, present);
            }
            if (!present) {
                continue;
            }
            String line = i == capacity - 1
                    ? String.join("\n", Arrays.copyOfRange(lines, i, lines.length))
                    : lines[i];
            int colon = line.indexOf('：');
            key.setText(colon < 0
                    ? (line.contains("审核") || line.contains("成交") || line.startsWith("暂无")
                    || line.startsWith("请选择") ? "状态" : "资料")
                    : line.substring(0, colon));
            value.setText(colon < 0 ? line : line.substring(colon + 1).stripLeading());
            value.setAccessibleText(key.getText() + "：" + value.getText());
            if (cell != null) {
                Label extra = (Label) find(grid, gridId + "Extra" + i);
                String[] contact = value.getText().split(" · ", 2);
                boolean phone = contact.length == 2 && contact[1].matches("[0-9+() —-]{5,}");
                extra.setText(phone ? contact[1] : "");
                PictureView.visible(extra, phone);
                if (phone) {
                    value.setText(contact[0]);
                }
                boolean wide = columns > 1 && (key.getText().equals("房产编号")
                        || key.getText().contains("身份证") || key.getText().contains("证件号")
                        || key.getText().contains("位置") || key.getText().contains("说明")
                        || key.getText().contains("介绍") || key.getText().contains("月租")
                        || key.getText().endsWith("时间") || value.getText().contains("\n"));
                int span = wide ? columns : 1;
                if (column + span > columns) {
                    row++;
                    column = 0;
                }
                GridPane.setColumnIndex(cell, column);
                GridPane.setRowIndex(cell, row);
                GridPane.setColumnSpan(cell, span);
                column += span;
                if (column == columns) {
                    row++;
                    column = 0;
                }
                boolean emphasis = key.getText().contains("月租") || key.getText().contains("状态")
                        || key.getText().contains("结果") || colon < 0;
                value.setStyle(emphasis ? "-fx-font-weight: bold;" : "");
                cell.setAccessibleText(key.getText() + "：" + value.getAccessibleText());
            }
        }
    }
    private static Node find(Parent root, String id) {
        for (Node child : root.getChildrenUnmodifiable()) {
            if (id.equals(child.getId())) {
                return child;
            }
            if (child instanceof Parent parent) {
                Node found = find(parent, id);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
