package org.example.houserentalsystem.util;
import org.example.houserentalsystem.model.Role;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
public final class Validators {
    private static final DateTimeFormatter BASIC_DATE = DateTimeFormatter.BASIC_ISO_DATE;
    public static final int MAX_TAGS = 6;
    public static final int MAX_TAG_LENGTH = 8;
    private Validators() {
    }
    public static String text(String value, String label, int maxLength) {
        if (value == null || value.isBlank()) { return label + "不能为空"; }
        if (value.trim().length() > maxLength) { return label + "最多 " + maxLength + " 个字"; }
        return null;
    }
    public static java.util.List<String> tags(String value) {
        java.util.List<String> result = new java.util.ArrayList<>();
        for (String part : (value == null ? "" : value).split("[,，、\\s]+")) {
            String tag = part.strip();
            if (tag.isEmpty()) { continue; }
            if (tag.length() > MAX_TAG_LENGTH) { throw new IllegalArgumentException("每个标签最多 " + MAX_TAG_LENGTH + " 个字"); }
            if (!result.contains(tag)) { result.add(tag); }
        }
        if (result.size() > MAX_TAGS) { throw new IllegalArgumentException("自定义标签最多 " + MAX_TAGS + " 个"); }
        return result;
    }
    public static String loginName(String value) { return text(value, "登录名", 64); }
    public static String identity(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!trimmed.matches("[1-9]\\d{16}[\\dX]")) { return "身份证号须为 18 位，首位不能为 0，末位为数字或大写 X"; }
        try {
            LocalDate.parse(trimmed.substring(6, 14), BASIC_DATE);
        } catch (DateTimeParseException ex) { return "身份证第 7-14 位不是有效出生日期"; }
        return null;
    }
    public static String phone(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!trimmed.matches("\\d{11,12}")) { return "联系电话须为 11 或 12 位数字"; }
        return null;
    }
    public static String password(Role role, String value) {
        int min = role == Role.LANDLORD || role == Role.AGENT ? 8 : 3;
        if (value == null || value.length() < min) { return "密码至少 " + min + " 位"; }
        return null;
    }
    public static String staffNo(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!trimmed.matches("\\d{4}")) { return "中介人员编号须为 4 位数字"; }
        return null;
    }
    public static String unitNo(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!trimmed.matches("\\d{9}")) { return "房产编号须为 9 位数字"; }
        return null;
    }
    public static String companyNo(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!trimmed.matches("\\d{8}")) { return "公司编号须为 8 位数字"; }
        return null;
    }
    public static String sex(String value) {
        if (!"男".equals(value) && !"女".equals(value)) { return "性别只能选择男或女"; }
        return null;
    }
    public static String positive(BigDecimal value, String label) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) { return label + "必须大于 0"; }
        return null;
    }
    public static String dateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) { return "请填写起租日和退租日"; }
        if (!start.isBefore(end)) { return "起租日必须早于退租日"; }
        return null;
    }
    public static String firstError(String... messages) {
        for (String message : messages) {
            if (message != null) { return message; }
        }
        return null;
    }
}
