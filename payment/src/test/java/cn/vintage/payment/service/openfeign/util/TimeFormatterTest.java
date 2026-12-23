package cn.vintage.payment.service.openfeign.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class TimeFormatterTest {

    @Test
    void parsesIsoAndSpaceFormattedTimestamps() {
        assertNotNull(new TimeFormatter());
        assertNull(TimeFormatter.StrToLocalDateTime(null));
        assertEquals(LocalDateTime.of(2026, 12, 22, 10, 15, 30, 1000_000),
                TimeFormatter.StrToLocalDateTime("2026-12-22T10:15:30+08:00"));
        assertEquals(LocalDateTime.of(2026, 12, 22, 10, 15, 30, 1000_000),
                TimeFormatter.StrToLocalDateTime("2026-12-22 10:15:30"));
        // 已带毫秒的输入会被再追加 ".001"，解析失败（生产代码现状）
        assertThrows(java.time.format.DateTimeParseException.class,
                () -> TimeFormatter.StrToLocalDateTime("2026-12-22 10:15:30.100"));
    }
}
