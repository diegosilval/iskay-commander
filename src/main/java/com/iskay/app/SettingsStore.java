package com.iskay.app;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Loads and saves {@link Settings} as a .properties file (by default in the user's home). */
public final class SettingsStore {

    private final Path file;
    private final Path legacyFile;

    public SettingsStore(Path file) {
        this(file, null);
    }

    /** {@code legacyFile} (may be null) is migrated to {@code file} on the first load. */
    public SettingsStore(Path file, Path legacyFile) {
        this.file = file;
        this.legacyFile = legacyFile;
    }

    public static SettingsStore inUserHome() {
        Path home = Path.of(System.getProperty("user.home"));
        return new SettingsStore(home.resolve(AppConfig.SETTINGS_FILE), home.resolve(AppConfig.LEGACY_SETTINGS_FILE));
    }

    /** Never fails: a missing or broken file gives the defaults. */
    public Settings load() {
        migrateLegacyFile();
        Settings defaults = Settings.defaults();
        if (!Files.isRegularFile(file)) {
            return defaults;
        }
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(in);
        } catch (IOException | IllegalArgumentException e) {
            return defaults;
        }
        return new Settings(
                path(p, "left.path", defaults.leftDir()),
                path(p, "right.path", defaults.rightDir()),
                number(p, "window.width", defaults.width()),
                number(p, "window.height", defaults.height()),
                number(p, "window.x", defaults.x()),
                number(p, "window.y", defaults.y()),
                Boolean.parseBoolean(p.getProperty("window.maximized", "false")),
                text(p, "viewer", defaults.viewer()),
                text(p, "editor", defaults.editor()));
    }

    public void save(Settings s) throws IOException {
        Properties p = new Properties();
        p.setProperty("left.path", s.leftDir().toString());
        p.setProperty("right.path", s.rightDir().toString());
        p.setProperty("window.width", Double.toString(s.width()));
        p.setProperty("window.height", Double.toString(s.height()));
        p.setProperty("window.x", Double.toString(s.x()));
        p.setProperty("window.y", Double.toString(s.y()));
        p.setProperty("window.maximized", Boolean.toString(s.maximized()));
        p.setProperty("viewer", s.viewer());
        p.setProperty("editor", s.editor());
        try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            p.store(out, AppConfig.APP_NAME + " settings (viewer/editor: program used by F3/F4)");
        }
    }

    /**
     * First run after the rename: copy the old settings file to the new name. The old file is
     * kept untouched (non-destructive); once the new file exists this does nothing.
     */
    private void migrateLegacyFile() {
        if (legacyFile == null || Files.exists(file) || !Files.isRegularFile(legacyFile)) {
            return;
        }
        try {
            Files.copy(legacyFile, file);
        } catch (IOException e) {
            System.err.println("No se pudo migrar la configuración anterior: " + e.getMessage());
        }
    }

    private static Path path(Properties p, String key, Path fallback) {
        String value = p.getProperty(key);
        try {
            return value == null || value.isBlank() ? fallback : Path.of(value);
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static double number(Properties p, String key, double fallback) {
        try {
            return Double.parseDouble(p.getProperty(key, ""));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String text(Properties p, String key, String fallback) {
        String value = p.getProperty(key);
        return value == null || value.isBlank() ? fallback : value.strip();
    }
}
