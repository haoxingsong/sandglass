package io.github.haoxingsong.sandglass.service;

import io.github.haoxingsong.sandglass.model.SoundRecord;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * 提示音目录：内置音 + 用户导入的音频，负责 id 到播放地址的解析与导入文件管理。
 */
public final class SoundLibrary {

    public record Option(String id, String name, boolean builtin) {
        @Override
        public String toString() {
            return name;
        }
    }

    public static final String DEFAULT_ID = BuiltinSound.CHIME.id();

    private static final List<String> SUPPORTED_EXTENSIONS =
            List.of(".mp3", ".wav", ".m4a", ".aac", ".aiff", ".aif");

    private final StorageService storage;
    private final List<SoundRecord> imported = new ArrayList<>();

    public SoundLibrary(StorageService storage, List<SoundRecord> records) {
        this.storage = storage;
        if (records != null) {
            for (SoundRecord record : records) {
                if (isValid(record)) {
                    imported.add(record);
                }
            }
        }
    }

    public List<Option> options() {
        List<Option> options = new ArrayList<>();
        for (BuiltinSound sound : BuiltinSound.values()) {
            options.add(new Option(sound.id(), sound.displayName(), true));
        }
        for (SoundRecord record : imported) {
            options.add(new Option(record.id(), record.name(), false));
        }
        return options;
    }

    public Option defaultOption() {
        return new Option(DEFAULT_ID, BuiltinSound.CHIME.displayName(), true);
    }

    public Option find(String id) {
        if (id != null) {
            for (Option option : options()) {
                if (option.id().equals(id)) {
                    return option;
                }
            }
        }
        return defaultOption();
    }

    /**
     * 校验扩展名并复制到应用数据目录。
     */
    public Option importFile(Path source) throws IOException {
        String fileName = source.getFileName().toString();
        String extension = extensionOf(fileName).toLowerCase(Locale.ROOT);
        if (!SUPPORTED_EXTENSIONS.contains(extension)) {
            throw new IOException("不支持的音频格式，仅支持 MP3 / WAV / M4A / AAC / AIFF");
        }
        if (!Files.isRegularFile(source)) {
            throw new IOException("文件不存在或无法读取");
        }
        Path copied = storage.importSound(source);
        String displayName = stripExtension(fileName);
        if (displayName.isBlank()) {
            displayName = "自定义提示音";
        }
        SoundRecord record = new SoundRecord(
                "file:" + UUID.randomUUID().toString().replace("-", ""),
                displayName,
                copied.getFileName().toString());
        imported.add(record);
        return new Option(record.id(), record.name(), false);
    }

    public void remove(String id) {
        SoundRecord target = null;
        for (SoundRecord record : imported) {
            if (record.id().equals(id)) {
                target = record;
                break;
            }
        }
        if (target == null) {
            return;
        }
        imported.remove(target);
        try {
            Files.deleteIfExists(storage.soundPath(target.fileName()));
        } catch (IOException ignored) {
            // 文件删除失败不影响移除记录
        }
    }

    public List<SoundRecord> importedRecords() {
        return List.copyOf(imported);
    }

    /**
     * 解析播放地址；文件缺失或 id 无效时回退到内置铃声，保证一定能响。
     */
    public URL resolveUrl(String id) {
        Option option = find(id);
        if (option.builtin()) {
            BuiltinSound sound = BuiltinSound.byId(option.id());
            if (sound != null) {
                URL url = SoundLibrary.class.getResource(sound.resourcePath());
                if (url != null) {
                    return url;
                }
            }
        } else {
            for (SoundRecord record : imported) {
                if (record.id().equals(option.id())) {
                    Path file = storage.soundPath(record.fileName());
                    if (Files.isRegularFile(file)) {
                        try {
                            return file.toUri().toURL();
                        } catch (IOException ignored) {
                            // 回退到内置铃声
                        }
                    }
                }
            }
        }
        return SoundLibrary.class.getResource(BuiltinSound.CHIME.resourcePath());
    }

    public String displayName(String id) {
        return find(id).name();
    }

    private static boolean isValid(SoundRecord record) {
        return record != null
                && record.id() != null && !record.id().isBlank()
                && record.fileName() != null && !record.fileName().isBlank();
    }

    private static String extensionOf(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot);
    }

    private static String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot <= 0 ? fileName : fileName.substring(0, dot);
    }
}
