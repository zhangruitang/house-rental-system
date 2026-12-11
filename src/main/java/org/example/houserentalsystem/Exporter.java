package org.example.houserentalsystem;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.BufferedWriter;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
public final class Exporter {
    private Exporter() {
    }
    public static String save(Stage owner, String title, List<String> headers, List<List<String>> rows) throws Exception {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("导出表格");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("csv 表格", "*.csv"));
        chooser.setInitialFileName(title + ".csv");
        File file = chooser.showSaveDialog(owner);
        if (file == null) {
            return null;
        }
        try (BufferedWriter writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write('\uFEFF');
            writeLine(writer, headers);
            for (List<String> row : rows) {
                writeLine(writer, row);
            }
        }
        return file.getAbsolutePath();
    }
    private static void writeLine(BufferedWriter writer, List<String> values) throws Exception {
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                writer.write(',');
            }
            writer.write(escape(values.get(i)));
        }
        writer.write("\r\n");
    }
    private static String escape(String value) {
        String text = value == null ? "" : value;
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return '"' + text.replace("\"", "\"\"") + '"';
        }
        return text;
    }
}
