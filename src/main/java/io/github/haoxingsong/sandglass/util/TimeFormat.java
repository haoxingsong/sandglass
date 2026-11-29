package io.github.haoxingsong.sandglass.util;

/**
 * 时间显示格式化：默认 MM:SS，超过 1 小时显示 H:MM:SS。
 */
public final class TimeFormat {

    private TimeFormat() {
    }

    public static String format(long millis) {
        long totalSeconds = Math.max(0, (long) Math.ceil(millis / 1000.0));
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%02d:%02d", minutes, seconds);
    }

    public static long toMillis(int hours, int minutes, int seconds) {
        return ((long) hours * 3600 + (long) minutes * 60 + seconds) * 1000L;
    }

    public static int hours(long millis) {
        return (int) (millis / 3_600_000L);
    }

    public static int minutes(long millis) {
        return (int) ((millis % 3_600_000L) / 60_000L);
    }

    public static int seconds(long millis) {
        return (int) ((millis % 60_000L) / 1000L);
    }
}
