package org.example.houserentalsystem.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * 时间与金额显示。
 * 数据库中的登记时间按 UTC 保存，界面统一按北京时间展示；日期比较使用本地业务日期。
 */
public final class TimeUtil {

    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    public static final ZoneOffset UTC = ZoneOffset.UTC;

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final java.text.DecimalFormat MONEY = new java.text.DecimalFormat("#,##0.00");

    private TimeUtil() {
    }

    /** 当前 UTC 时间，截到秒，模拟 SQL Server 的 sysutcdatetime()。 */
    public static LocalDateTime nowUtc() {
        return LocalDateTime.now(UTC).withNano(0);
    }

    /** 当前业务日期（北京时间）。 */
    public static LocalDate today() {
        return LocalDate.now(BUSINESS_ZONE);
    }

    public static String date(LocalDate value) {
        return value == null ? "—" : DATE.format(value);
    }

    public static String dateTime(LocalDateTime utc) {
        if (utc == null) {
            return "未记录";
        }
        return DATE_TIME.format(utc.atZone(UTC).withZoneSameInstant(BUSINESS_ZONE));
    }

    public static String money(BigDecimal value) {
        if (value == null) {
            return "—";
        }
        return MONEY.format(value.setScale(2, RoundingMode.HALF_UP));
    }

    public static String moneyPerMonth(BigDecimal value) {
        return money(value) + " 元/月";
    }

    public static String area(BigDecimal value) {
        if (value == null) {
            return "—";
        }
        return value.stripTrailingZeros().toPlainString() + " ㎡";
    }

    static {
        MONEY.setDecimalFormatSymbols(java.text.DecimalFormatSymbols.getInstance(Locale.CHINA));
    }
}