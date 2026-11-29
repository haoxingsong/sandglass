package io.github.haoxingsong.sandglass.model;

import java.util.List;
import java.util.Objects;

/**
 * 全部本地数据。缺省字段会被归一化为默认值，避免旧版本/异常文件导致启动失败。
 */
public record AppData(int version, AppSettings settings, List<TimerRecord> timers,
                      List<SoundRecord> sounds) {

    public static final int CURRENT_VERSION = 1;

    public AppData {
        version = version <= 0 ? CURRENT_VERSION : version;
        settings = settings == null ? AppSettings.defaults() : settings.normalized();
        timers = timers == null ? List.of()
                : timers.stream().filter(Objects::nonNull).toList();
        sounds = sounds == null ? List.of()
                : sounds.stream().filter(Objects::nonNull).toList();
    }

    public static AppData defaults() {
        return new AppData(CURRENT_VERSION, AppSettings.defaults(), List.of(), List.of());
    }
}
