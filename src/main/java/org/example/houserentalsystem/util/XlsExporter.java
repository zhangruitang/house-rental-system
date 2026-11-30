package org.example.houserentalsystem.util;

import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/**
 * 导出 .xls。不依赖第三方库：按 Excel 2003 XML（SpreadsheetML）生成，
 * Excel / WPS 均可直接打开，题目要求的“导出房屋租赁信息为 xls”由此实现。
 */
public final class XlsExporter {

    private XlsExporter() {
    }

    public static void export(Window owner, String defaultFileName, String sheetName,
                              List<String> headers, List<List<Object>> rows) throws IOException {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("导出为 Excel 文件");
        chooser.setInitialFileName(defaultFileName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel 文件 (*.xls)", "*.xls"));
        File file = chooser.showSaveDialog(owner);
        if (file == null) {
            return;
        }
        if (!file.getName().toLowerCase().endsWith(".xls")) {
            file = new File(file.getParentFile(), file.getName() + ".xls");
        }
        Files.writeString(file.toPath(), build(sheetName, headers, rows), StandardCharsets.UTF_8);
    }

    private static String build(String sheetName, List<String> headers, List<List<Object>> rows) {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<?mso-application progid=\"Excel.Sheet\"?>\n");
        xml.append("<Workbook xmlns=\"urn:schemas-microsoft-com:office:spreadsheet\"\n")
                .append(" xmlns:o=\"urn:schemas-microsoft-com:office:office\"\n")
                .append(" xmlns:x=\"urn:schemas-microsoft-com:office:excel\"\n")
                .append(" xmlns:ss=\"urn:schemas-microsoft-com:office:spreadsheet\">\n");
        xml.append(" <Styles>\n")
                .append("  <Style ss:ID=\"header\"><Font ss:Bold=\"1\"/>")
                .append("<Alignment ss:Horizontal=\"Center\" ss:Vertical=\"Center\"/>")
                .append("<Borders><Border ss:Position=\"Bottom\" ss:LineStyle=\"Continuous\" ss:Weight=\"1\"/>")
                .append("<Border ss:Position=\"Top\" ss:LineStyle=\"Continuous\" ss:Weight=\"1\"/>")
                .append("<Border ss:Position=\"Left\" ss:LineStyle=\"Continuous\" ss:Weight=\"1\"/>")
                .append("<Border ss:Position=\"Right\" ss:LineStyle=\"Continuous\" ss:Weight=\"1\"/>")
                .append("</Borders></Style>\n")
                .append("  <Style ss:ID=\"cell\"><Borders>")
                .append("<Border ss:Position=\"Bottom\" ss:LineStyle=\"Continuous\" ss:Weight=\"1\"/>")
                .append("<Border ss:Position=\"Left\" ss:LineStyle=\"Continuous\" ss:Weight=\"1\"/>")
                .append("<Border ss:Position=\"Right\" ss:LineStyle=\"Continuous\" ss:Weight=\"1\"/>")
                .append("</Borders></Style>\n")
                .append(" </Styles>\n");
        xml.append(" <Worksheet ss:Name=\"").append(escape(sheetName)).append("\">\n  <Table>\n");
        for (int i = 0; i < headers.size(); i++) {
            xml.append("   <Column ss:Index=\"").append(i + 1)
                    .append("\" ss:AutoFitWidth=\"0\" ss:Width=\"120\"/>\n");
        }
        xml.append("   <Row ss:Height=\"22\">\n");
        for (String header : headers) {
            xml.append("    <Cell ss:StyleID=\"header\"><Data ss:Type=\"String\">")
                    .append(escape(header)).append("</Data></Cell>\n");
        }
        xml.append("   </Row>\n");
        for (List<Object> row : rows) {
            xml.append("   <Row>\n");
            for (Object value : row) {
                if (value instanceof Number number) {
                    xml.append("    <Cell ss:StyleID=\"cell\"><Data ss:Type=\"Number\">")
                            .append(number).append("</Data></Cell>\n");
                } else {
                    xml.append("    <Cell ss:StyleID=\"cell\"><Data ss:Type=\"String\">")
                            .append(escape(value == null ? "" : value.toString())).append("</Data></Cell>\n");
                }
            }
            xml.append("   </Row>\n");
        }
        xml.append("  </Table>\n </Worksheet>\n</Workbook>\n");
        return xml.toString();
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}