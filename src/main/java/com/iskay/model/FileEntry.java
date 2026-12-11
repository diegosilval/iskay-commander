package com.iskay.model;

import java.nio.file.Path;

/**
 * One row of a file panel. Immutable and free of JavaFX so it can be tested in isolation.
 *
 * @param path          absolute path of the entry (for "..", the parent directory)
 * @param name          file name including extension ("..", for the parent link)
 * @param directory     true for directories (and for the parent link)
 * @param parentLink    true only for the ".." row
 * @param size          size in bytes (0 for directories)
 * @param modifiedMillis last modification time, epoch millis
 */
public record FileEntry(Path path, String name, boolean directory, boolean parentLink,
                        long size, long modifiedMillis) {

    public static final String PARENT_NAME = "..";

    public static FileEntry parentOf(Path parent, long modifiedMillis) {
        return new FileEntry(parent, PARENT_NAME, true, true, 0, modifiedMillis);
    }

    /** Name without extension for files; full name for directories. */
    public String baseName() {
        int dot = extensionDot();
        return dot < 0 ? name : name.substring(0, dot);
    }

    /** Extension without the dot for files; empty for directories. */
    public String extension() {
        int dot = extensionDot();
        return dot < 0 ? "" : name.substring(dot + 1);
    }

    /** Text shown in the "Nombre" column: directories in brackets, like Total Commander. */
    public String displayName() {
        return directory ? "[" + name + "]" : baseName();
    }

    private int extensionDot() {
        if (directory) {
            return -1;
        }
        int dot = name.lastIndexOf('.');
        // ".gitignore" has no base name: treat it as a name without extension.
        return dot <= 0 || dot == name.length() - 1 ? -1 : dot;
    }
}
