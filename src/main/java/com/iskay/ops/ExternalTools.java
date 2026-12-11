package com.iskay.ops;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Launches external programs. Calls may block briefly: run them off the UI thread. */
public final class ExternalTools {

    private ExternalTools() {
    }

    /** Opens the file with the application Windows associates with its extension. */
    public static void openWithAssociatedApp(Path file) throws IOException {
        requireRegularFile(file);
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
            Desktop.getDesktop().open(file.toFile());
        } else {
            new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", file.toString()).start();
        }
    }

    /** Starts {@code program} with the file as its only argument (e.g. notepad.exe). */
    public static void openWith(String program, Path file) throws IOException {
        requireRegularFile(file);
        new ProcessBuilder(program, file.toString()).start();
    }

    private static void requireRegularFile(Path file) throws IOException {
        if (!Files.isRegularFile(file)) {
            throw new IOException("No es un archivo: " + file);
        }
    }
}
