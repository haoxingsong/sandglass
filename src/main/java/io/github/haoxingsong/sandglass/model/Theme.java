package io.github.haoxingsong.sandglass.model;

/**
 * 应用主题。
 */
public enum Theme {

    DARK("深色", "/io/github/haoxingsong/sandglass/css/theme-dark.css"),
    LIGHT("浅色", "/io/github/haoxingsong/sandglass/css/theme-light.css");

    private final String displayName;
    private final String stylesheet;

    Theme(String displayName, String stylesheet) {
        this.displayName = displayName;
        this.stylesheet = stylesheet;
    }

    public String displayName() {
        return displayName;
    }

    public String stylesheet() {
        return stylesheet;
    }

    public Theme toggled() {
        return this == DARK ? LIGHT : DARK;
    }

    public static Theme fromName(String name) {
        if (name == null) {
            return DARK;
        }
        for (Theme theme : values()) {
            if (theme.name().equalsIgnoreCase(name)) {
                return theme;
            }
        }
        return DARK;
    }
}
