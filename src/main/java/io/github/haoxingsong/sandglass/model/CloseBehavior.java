package io.github.haoxingsong.sandglass.model;

/**
 * 关闭主窗口时的行为。
 */
public enum CloseBehavior {

    MINIMIZE_TO_TRAY("最小化到系统托盘"),
    EXIT("直接退出应用");

    private final String displayName;

    CloseBehavior(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static CloseBehavior fromName(String name) {
        if (name == null) {
            return MINIMIZE_TO_TRAY;
        }
        for (CloseBehavior behavior : values()) {
            if (behavior.name().equalsIgnoreCase(name)) {
                return behavior;
            }
        }
        return MINIMIZE_TO_TRAY;
    }
}
