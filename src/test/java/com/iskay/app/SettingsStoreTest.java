package com.iskay.app;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsStoreTest {

    @TempDir
    Path tmp;

    @Test
    void savesAndRestoresEverything() throws IOException {
        SettingsStore store = new SettingsStore(tmp.resolve("s.properties"));
        Settings saved = new Settings(Path.of("C:\\uno"), Path.of("D:\\dos dos"), 1234, 567,
                10, 20, true, "viewer.exe", "C:\\Program Files\\Editor\\ed.exe");

        store.save(saved);

        assertEquals(saved, store.load());
    }

    @Test
    void missingFileGivesDefaults() {
        assertEquals(Settings.defaults(), new SettingsStore(tmp.resolve("none.properties")).load());
    }

    @Test
    void migratesTheLegacyFileOnFirstLoadAndKeepsIt() throws IOException {
        Path legacy = Files.writeString(tmp.resolve(AppConfig.LEGACY_SETTINGS_FILE), "left.path=C\\:\\\\viejo\neditor=ed.exe\n");
        Path current = tmp.resolve(AppConfig.SETTINGS_FILE);

        Settings loaded = new SettingsStore(current, legacy).load();

        assertEquals(Path.of("C:\\viejo"), loaded.leftDir());
        assertEquals("ed.exe", loaded.editor());
        assertTrue(Files.exists(current), "migrated to the new name");
        assertTrue(Files.exists(legacy), "old file is left untouched");
    }

    @Test
    void doesNotMigrateWhenTheNewFileAlreadyExists() throws IOException {
        Path legacy = Files.writeString(tmp.resolve(AppConfig.LEGACY_SETTINGS_FILE), "editor=viejo.exe\n");
        Path current = Files.writeString(tmp.resolve(AppConfig.SETTINGS_FILE), "editor=nuevo.exe\n");

        assertEquals("nuevo.exe", new SettingsStore(current, legacy).load().editor());
    }

    @Test
    void settingsFileUsesTheNewName() {
        assertEquals(".iskay.properties", AppConfig.SETTINGS_FILE);
    }

    @Test
    void brokenValuesFallBackToDefaults() throws IOException {
        Path file = Files.writeString(tmp.resolve("s.properties"), "window.width=abc\neditor=\n");

        Settings loaded = new SettingsStore(file).load();

        assertEquals(Settings.defaults().width(), loaded.width());
        assertEquals(AppConfig.DEFAULT_EDITOR, loaded.editor());
    }
}
