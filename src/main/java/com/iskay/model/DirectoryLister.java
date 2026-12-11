package com.iskay.model;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

/** Reads the contents of a directory into {@link FileEntry} rows. */
public final class DirectoryLister {

    private DirectoryLister() {
    }

    /**
     * Lists {@code dir}. The ".." entry comes first when the directory has a parent.
     * Entries whose attributes cannot be read (e.g. locked system files) are skipped.
     *
     * @throws IOException if the directory itself cannot be opened
     */
    public static List<FileEntry> list(Path dir) throws IOException {
        List<FileEntry> entries = new ArrayList<>();
        Path parent = dir.getParent();
        if (parent != null) {
            entries.add(FileEntry.parentOf(parent, modifiedOf(dir)));
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path child : stream) {
                FileEntry entry = read(child);
                if (entry != null) {
                    entries.add(entry);
                }
            }
        }
        return entries;
    }

    private static FileEntry read(Path child) {
        try {
            BasicFileAttributes attrs = Files.readAttributes(child, BasicFileAttributes.class);
            boolean dir = attrs.isDirectory();
            return new FileEntry(child, child.getFileName().toString(), dir, false,
                    dir ? 0 : attrs.size(), attrs.lastModifiedTime().toMillis());
        } catch (IOException | SecurityException e) {
            return null;
        }
    }

    private static long modifiedOf(Path dir) {
        try {
            return Files.getLastModifiedTime(dir, LinkOption.NOFOLLOW_LINKS).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }
}
