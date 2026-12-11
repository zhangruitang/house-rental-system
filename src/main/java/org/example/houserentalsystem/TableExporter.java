package org.example.houserentalsystem;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.example.houserentalsystem.ui.Dialogs;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
public final class TableExporter {
    private TableExporter() {
    }
    public static void export(AppSession session, String title, TableView<?> table) {
        List<String> headers = new ArrayList<>();
        for (TableColumn<?, ?> column : table.getColumns()) {
            if (column.isVisible()) {
                headers.add(column.getText());
            }
        }
        List<List<String>> rows = new ArrayList<>();
        for (Object item : table.getItems()) {
            List<String> values = new ArrayList<>();
            for (TableColumn<?, ?> rawColumn : table.getColumns()) {
                if (!rawColumn.isVisible()) {
                    continue;
                }
                values.add(Objects.toString(cellData(rawColumn, item), ""));
            }
            rows.add(values);
        }
        try {
            String file = Exporter.save(session.stage(), title, headers, rows);
            if (file != null) {
                Dialogs.info(session.stage(), "已导出：\n" + file);
            }
        } catch (Exception failure) {
            Dialogs.error(session.stage(), "导出失败：" + failure.getMessage());
        }
    }
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Object cellData(TableColumn<?, ?> column, Object item) {
        return ((TableColumn) column).getCellData(item);
    }
}
