package io.github.haoxingsong.sandglass.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TimeFormatTest {

    @Test
    void formatsMinutesAndSeconds() {
        assertEquals("00:00", TimeFormat.format(0));
        assertEquals("00:01", TimeFormat.format(1));
        assertEquals("00:03", TimeFormat.format(2_100));
        assertEquals("03:00", TimeFormat.format(180_000));
        assertEquals("25:00", TimeFormat.format(1_500_000));
        assertEquals("59:59", TimeFormat.format(3_599_000));
    }

    @Test
    void formatsHoursWhenNeeded() {
        assertEquals("1:00:00", TimeFormat.format(3_600_000));
        assertEquals("2:05:09", TimeFormat.format(2 * 3_600_000L + 5 * 60_000L + 9_000L));
    }

    @Test
    void convertsBetweenPartsAndMillis() {
        long millis = TimeFormat.toMillis(1, 2, 3);
        assertEquals(3_723_000, millis);
        assertEquals(1, TimeFormat.hours(millis));
        assertEquals(2, TimeFormat.minutes(millis));
        assertEquals(3, TimeFormat.seconds(millis));
    }
}
