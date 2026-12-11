package org.example.houserentalsystem.util;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
public final class TimeUtil {
    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");
    public static final ZoneOffset UTC = ZoneOffset.UTC;
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private TimeUtil() {
    }
    public static LocalDate today() { return LocalDate.now(BUSINESS_ZONE); }
    public static String dateTime(LocalDateTime utc) {
        if (utc == null) { return "未记录"; }
        return DATE_TIME.format(utc.atZone(UTC).withZoneSameInstant(BUSINESS_ZONE));
    }
}
