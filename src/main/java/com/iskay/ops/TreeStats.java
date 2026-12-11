package com.iskay.ops;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;

/**
 * Size of a set of files and folders, used as the "total" of a progress bar.
 *
 * @param entries files plus directories
 * @param bytes   sum of file sizes
 */
record TreeStats(long entries, long bytes) {

    /** Counts what is readable; unreadable parts are ignored (the real operation will report them). */
    static TreeStats count(List<Path> roots) {
        long[] totals = new long[2];
        for (Path root : roots) {
            if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS)) {
                continue;
            }
            try {
                Files.walkFileTree(root, new SimpleFileVisitor<>() {
                    @Override
                    public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                        totals[0]++;
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                        totals[0]++;
                        totals[1] += attrs.size();
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException exc) {
                        return FileVisitResult.CONTINUE;
                    }
                });
            } catch (IOException e) {
                // ignore: only an estimate
            }
        }
        return new TreeStats(totals[0], totals[1]);
    }
}
