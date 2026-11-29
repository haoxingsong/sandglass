package io.github.haoxingsong.sandglass.service;

import io.github.haoxingsong.sandglass.model.SoundRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundLibraryTest {

    @TempDir
    Path tempDir;

    @Test
    void exposesBuiltinOptionsAndResolvesIds() {
        SoundLibrary library = new SoundLibrary(new StorageService(tempDir), List.of());

        assertEquals(2, library.options().size());
        assertTrue(library.options().stream().allMatch(SoundLibrary.Option::builtin));
        assertEquals(BuiltinSound.CHIME.displayName(), library.find(null).name());
        assertNotNull(library.resolveUrl("builtin:pulse"));
        assertNotNull(library.resolveUrl("unknown-id"));
    }

    @Test
    void importsCustomSoundAndCanRemoveIt() throws IOException {
        Path source = tempDir.resolve("我的铃声.WAV");
        Files.write(source, new byte[]{1, 2, 3});

        SoundLibrary library = new SoundLibrary(new StorageService(tempDir), List.of());
        SoundLibrary.Option option = library.importFile(source);

        assertFalse(option.builtin());
        assertEquals("我的铃声", option.name());
        assertEquals(1, library.importedRecords().size());
        Path copied = new StorageService(tempDir).soundPath(library.importedRecords().get(0).fileName());
        assertTrue(Files.isRegularFile(copied));

        library.remove(option.id());
        assertTrue(library.importedRecords().isEmpty());
        assertFalse(Files.exists(copied));
    }

    @Test
    void rejectsUnsupportedAudioExtension() throws IOException {
        Path source = tempDir.resolve("notes.txt");
        Files.writeString(source, "hello");

        SoundLibrary library = new SoundLibrary(new StorageService(tempDir), List.of());

        assertThrows(IOException.class, () -> library.importFile(source));
        assertTrue(library.importedRecords().isEmpty());
    }

    @Test
    void loadsExistingImportedRecords() {
        SoundRecord record = new SoundRecord("file:1", "既有铃声", "abc.mp3");
        SoundLibrary library = new SoundLibrary(new StorageService(tempDir), List.of(record));

        assertEquals(3, library.options().size());
        assertEquals("既有铃声", library.find("file:1").name());
        assertNotNull(library.resolveUrl("file:1"));
    }
}
