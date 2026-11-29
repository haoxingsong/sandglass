package io.github.haoxingsong.sandglass.model;

/**
 * 倒计时持久化记录。
 */
public record TimerRecord(String id, String name, long totalMillis, long remainingMillis,
                          String state, String soundId) {
}
