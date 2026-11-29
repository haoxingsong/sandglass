package io.github.haoxingsong.sandglass.model;

/**
 * 用户设置（持久化到 data.json）。
 */
public record AppSettings(Theme theme, CloseBehavior closeBehavior) {

    public static AppSettings defaults() {
        return new AppSettings(Theme.DARK, CloseBehavior.MINIMIZE_TO_TRAY);
    }

    public AppSettings normalized() {
        return new AppSettings(
                theme == null ? Theme.DARK : theme,
                closeBehavior == null ? CloseBehavior.MINIMIZE_TO_TRAY : closeBehavior);
    }

    public AppSettings withTheme(Theme newTheme) {
        return new AppSettings(newTheme, closeBehavior);
    }

    public AppSettings withCloseBehavior(CloseBehavior behavior) {
        return new AppSettings(theme, behavior);
    }
}
