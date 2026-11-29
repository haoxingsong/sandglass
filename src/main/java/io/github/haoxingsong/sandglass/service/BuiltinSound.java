package io.github.haoxingsong.sandglass.service;

/**
 * 内置提示音，随应用打包在 resources/audio 下。
 */
public enum BuiltinSound {

    CHIME("builtin:chime", "清脆铃音", "/io/github/haoxingsong/sandglass/audio/chime.wav"),
    PULSE("builtin:pulse", "柔和脉冲", "/io/github/haoxingsong/sandglass/audio/pulse.wav");

    private final String id;
    private final String displayName;
    private final String resourcePath;

    BuiltinSound(String id, String displayName, String resourcePath) {
        this.id = id;
        this.displayName = displayName;
        this.resourcePath = resourcePath;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String resourcePath() {
        return resourcePath;
    }

    public static BuiltinSound byId(String id) {
        for (BuiltinSound sound : values()) {
            if (sound.id.equals(id)) {
                return sound;
            }
        }
        return null;
    }
}
