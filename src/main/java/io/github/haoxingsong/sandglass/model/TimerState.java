package io.github.haoxingsong.sandglass.model;

/**
 * 倒计时状态机：IDLE -> RUNNING -> PAUSED -> RUNNING -> ... -> FINISHED。
 */
public enum TimerState {

    IDLE("空闲"),
    RUNNING("运行中"),
    PAUSED("已暂停"),
    FINISHED("已完成");

    private final String displayName;

    TimerState(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
