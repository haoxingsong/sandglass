package io.github.haoxingsong.sandglass.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.haoxingsong.sandglass.model.AppData;
import io.github.haoxingsong.sandglass.model.AppSettings;
import io.github.haoxingsong.sandglass.model.SoundRecord;
import io.github.haoxingsong.sandglass.model.TimerRecord;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * 本地 JSON 持久化：数据保存在 %APPDATA%/Sandglass（Windows）或其他平台用户目录下。
 */
public final class StorageService {

    private static final String APP_DIR_NAME = "Sandglass";
    private static final String DATA_FILE_NAME = "data.json";
    private static final String SOUNDS_DIR_NAME = "sounds";

    private final Path dataDir;
    private final Path dataFile;
    private final Path soundsDir;
    private final ObjectMapper mapper;

    public StorageService(Path dataDir) {
        this.dataDir = Objects.requireNonNull(dataDir, "dataDir");
        this.dataFile = dataDir.resolve(DATA_FILE_NAME);
        this.soundsDir = dataDir.resolve(SOUNDS_DIR_NAME);
        this.mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public static StorageService createDefault() {
        String appData = System.getenv("APPDATA");
        Path base;
        if (appData != null && !appData.isBlank()) {
            base = Paths.get(appData);
        } else {
            base = Paths.get(System.getProperty("user.home"), ".config");
        }
        return new StorageService(base.resolve(APP_DIR_NAME));
    }

    public AppData load() {
        if (!Files.isRegularFile(dataFile)) {
            return AppData.defaults();
        }
        try {
            AppData raw = mapper.readValue(dataFile.toFile(), AppData.class);
            return normalize(raw);
        } catch (IOException | RuntimeException exception) {
            backupBrokenFile();
            return AppData.defaults();
        }
    }

    public void save(AppData data) throws IOException {
        Files.createDirectories(dataDir);
        Path temp = Files.createTempFile(dataDir, "data-", ".tmp");
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(temp.toFile(), data);
            try {
                Files.move(temp, dataFile,
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temp, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /**
     * 把外部音频复制到数据目录，返回复制后的目标路径（文件名随机以避免冲突）。
     */
    public Path importSound(Path source) throws IOException {
        Files.createDirectories(soundsDir);
        String extension = extensionOf(source.getFileName().toString());
        String fileName = UUID.randomUUID().toString().replace("-", "") + extension;
        Path target = soundsDir.resolve(fileName);
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        return target;
    }

    public Path soundPath(String fileName) {
        return soundsDir.resolve(fileName);
    }

    public Path dataDir() {
        return dataDir;
    }

    public Path dataFile() {
        return dataFile;
    }

    public Path soundsDir() {
        return soundsDir;
    }

    private AppData normalize(AppData raw) {
        List<TimerRecord> timers = new ArrayList<>();
        for (TimerRecord record : raw.timers()) {
            if (record == null || record.id() == null || record.id().isBlank()
                    || record.name() == null || record.totalMillis() <= 0) {
                continue;
            }
            long remaining = Math.max(0, Math.min(record.remainingMillis(), record.totalMillis()));
            String state = record.state() == null ? "IDLE" : record.state();
            timers.add(new TimerRecord(record.id(), record.name(), record.totalMillis(),
                    remaining, state, record.soundId()));
        }

        List<SoundRecord> sounds = new ArrayList<>();
        for (SoundRecord sound : raw.sounds()) {
            if (sound != null && sound.id() != null && !sound.id().isBlank()
                    && sound.fileName() != null && !sound.fileName().isBlank()) {
                sounds.add(new SoundRecord(sound.id(), sound.name() == null ? "自定义提示音" : sound.name(),
                        sound.fileName()));
            }
        }

        return new AppData(AppData.CURRENT_VERSION, raw.settings(), timers, sounds);
    }

    private void backupBrokenFile() {
        try {
            String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            Files.move(dataFile, dataDir.resolve("data.corrupt-" + stamp + ".json"),
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
            // 备份失败不应阻止应用启动
        }
    }

    private static String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot).toLowerCase();
    }
}
