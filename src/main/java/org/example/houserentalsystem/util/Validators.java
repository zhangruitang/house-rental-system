package org.example.houserentalsystem.util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * 输入校验。返回 null 表示通过，否则返回可直接展示给用户的中文提示。
 * 规则与《数据库初步设计》表 4-12、CHECK 约束清单一致。
 */
public final class Validators {

    private static final DateTimeFormatter BASIC_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private Validators() {
    }

    public static String text(String value, String label, int maxLength) {
        if (value == null || value.isBlank()) {
            return label + "不能为空";
        }
        if (value.trim().length() > maxLength) {
            return label + "最多 " + maxLength + " 个字";
        }
        return null;
    }

    public static String loginName(String value) {
        String error = text(value, "登录名", 64);
        if (error != null) {
            return error;
        }
        if (!value.trim().matches("[A-Za-z0-9_]{3,64}")) {
            return "登录名只能包含字母、数字或下划线，至少 3 位";
        }
        return null;
    }

    /** 18 位证件号：首位 1-9，前 17 位数字，末位数字或大写 X，第 7-14 位为有效出生日期。 */
    public static String identity(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!trimmed.matches("[1-9]\\d{16}[\\dX]")) {
            return "身份证号须为 18 位，首位不能为 0，末位为数字或大写 X";
        }
        try {
            LocalDate birth = LocalDate.parse(trimmed.substring(6, 14), BASIC_DATE);
            if (birth.isAfter(LocalDate.now())) {
                return "身份证中的出生日期不能晚于今天";
            }
            if (birth.getYear() < 1900) {
                return "身份证中的出生日期不合法";
            }
        } catch (DateTimeParseException ex) {
            return "身份证第 7-14 位不是有效出生日期";
        }
        return null;
    }

    /** 联系电话：11 或 12 位数字。 */
    public static String phone(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!trimmed.matches("\\d{11,12}")) {
            return "联系电话须为 11 或 12 位数字";
        }
        return null;
    }

    public static String password(String value) {
        if (value == null || value.length() < 8) {
            return "密码至少 8 位";
        }
        return null;
    }

    public static String staffNo(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!trimmed.matches("\\d{4}")) {
            return "中介人员编号须为 4 位数字";
        }
        return null;
    }

    public static String unitNo(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!trimmed.matches("\\d{9}")) {
            return "房产编号须为 9 位数字";
        }
        return null;
    }

    public static String companyNo(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (!trimmed.matches("\\d{8}")) {
            return "公司编号须为 8 位数字";
        }
        return null;
    }

    public static String sex(String value) {
        if (!"男".equals(value) && !"女".equals(value)) {
            return "性别只能选择男或女";
        }
        return null;
    }

    public static String positive(BigDecimal value, String label) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            return label + "必须大于 0";
        }
        return null;
    }

    public static String dateRange(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            return "请填写起租日和退租日";
        }
        if (!start.isBefore(end)) {
            return "起租日必须早于退租日";
        }
        return null;
    }

    public static String firstError(String... messages) {
        for (String message : messages) {
            if (message != null) {
                return message;
            }
        }
        return null;
    }
}