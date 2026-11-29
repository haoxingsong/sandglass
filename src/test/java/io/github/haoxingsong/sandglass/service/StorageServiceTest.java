package io.github.haoxingsong.sandglass.service;

import io.github.haoxingsong.sandglass.model.AppData;
import io.github.haoxingsong.sandglass.model.AppSettings;
import io.github.haoxingsong.sandglass.model.CloseBehavior;
import io.github.haoxingsong.sandglass.model.SoundRecord;
import io.github.haoxingsong.sandglass.model.Theme;
import io.github.haoxingsong.sandglass.model.TimerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void savesAndLoadsRoundTrip() throws IOException {
        StorageService storage = new StorageService(tempDir);
        AppData data = new AppData(AppData.CURRENT_VERSION,
                new AppSettings(Theme.LIGHT, CloseBehavior.EXIT),
                List.of(new TimerRecord("t1", "泡面", 180_000, 120_000, "PAUSED", "builtin:pulse")),
                List.of(new SoundRecord("file:1", "我的铃声", "abc.mp3")));

        storage.save(data);
        AppData loaded = storage.load();

        assertEquals(Theme.LIGHT, loaded.settings().theme());
        assertEquals(CloseBehavior.EXIT, loaded.settings().closeBehavior());
        assertEquals(1, loaded.timers().size());
        TimerRecord record = loaded.timers().get(0);
        assertEquals("t1", record.id());
        assertEquals("泡面", record.name());
        assertEquals(180_000, record.totalMillis());
        assertEquals(120_000, record.remainingMillis());
        assertEquals("PAUSED", record.state());
        assertEquals("builtin:pulse", record.soundId());
        assertEquals(1, loaded.sounds().size());
        assertEquals("abc.mp3", loaded.sounds().get(0).fileName());
    }

    @Test
    void missingFileReturnsDefaults() {
        AppData loaded = new StorageService(tempDir).load();
        assertEquals(Theme.DARK, loaded.settings().theme());
        assertEquals(CloseBehavior.MINIMIZE_TO_TRAY, loaded.settings().closeBehavior());
        assertTrue(loaded.timers().isEmpty());
    }

    @Test
    void corruptFileIsBackedUpAndDefaultsReturned() throws IOException {
        Files.writeString(tempDir.resolve("data.json"), "{ this is not json");

        AppData loaded = new StorageService(tempDir).load();

        assertTrue(loaded.timers().isEmpty());
        assertFalse(Files.exists(tempDir.resolve("data.json")));
        try (Stream<Path> files = Files.list(tempDir)) {
            assertTrue(files.anyMatch(path ->
                    path.getFileName().toString().startsWith("data.corrupt-")));
        }
    }

    @Test
    void filtersInvalidRecordsAndClampsRemainingTime() throws IOException {
        String json = """
                {
                  "version": 1,
                  "settings": { "theme": "LIGHT" },
                  "timers": [
                    { "id": "a", "name": "有效", "totalMillis": 1000, "remainingMillis": 5000, "state": "RUNNING" },
                    { "id": "", "name": "无 id", "totalMillis": 1000, "remainingMillis": 0, "state": "IDLE" },
                    { "id": "b", "name": "零时长", "totalMillis": 0, "remainingMillis": 0, "state": "IDLE" }
                  ]
                }
                """;
        Files.writeString(tempDir.resolve("data.json"), json);

        AppData loaded = new StorageService(tempDir).load();

        assertEquals(1, loaded.timers().size());
        assertEquals(1000, loaded.timers().get(0).remainingMillis());
        assertEquals(CloseBehavior.MINIMIZE_TO_TRAY, loaded.settings().closeBehavior());
    }

    @Test
    void importSoundCopiesFileIntoSoundsDirectory() throws IOException {
        StorageService storage = new StorageService(tempDir);
        Path source = tempDir.resolve("my-ring.MP3");
        Files.write(source, new byte[]{1, 2, 3, 4});

        Path copied = storage.importSound(source);

        assertTrue(Files.isRegularFile(copied));
        assertEquals(4, Files.size(copied));
        assertEquals(storage.soundsDir(), copied.getParent());
        assertTrue(copied.getFileName().toString().endsWith(".mp3"));
    }
}
