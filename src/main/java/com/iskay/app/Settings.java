package com.iskay.app;

import java.nio.file.Path;

/**
 * Persisted state. x/y are NaN when the window position is unknown.
 */
public record Settings(Path leftDir, Path rightDir, double width, double height,
                       double x, double y, boolean maximized, String viewer, String editor) {

    public static Settings defaults() {
        Path home = Path.of(System.getProperty("user.home"));
        return new Settings(home, home, 1100, 700, Double.NaN, Double.NaN, false,
                AppConfig.DEFAULT_VIEWER, AppConfig.DEFAULT_EDITOR);
    }
}
