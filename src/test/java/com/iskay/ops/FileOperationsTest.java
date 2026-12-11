package com.iskay.ops;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.DosFileAttributeView;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileOperationsTest {

    @TempDir
    Path tmp;

    private Path src;
    private Path dst;

    @BeforeEach
    void setUp() throws IOException {
        src = Files.createDirectory(tmp.resolve("src"));
        dst = Files.createDirectory(tmp.resolve("dst"));
    }

    // ---- copy -----------------------------------------------------------------------------

    @Test
    void copiesASingleFileKeepingTheSource() throws IOException {
        Path file = write(src.resolve("a.txt"), "hola");

        ops(ConflictResolver.OVERWRITE).copy(List.of(file), dst);

        assertEquals("hola", read(dst.resolve("a.txt")));
        assertTrue(Files.exists(file));
    }

    @Test
    void copiesADirectoryRecursively() throws IOException {
        Path dir = Files.createDirectories(src.resolve("docs/sub/deep"));
        write(src.resolve("docs/one.txt"), "1");
        write(dir.resolve("two.txt"), "2");
        Files.createDirectory(src.resolve("docs/empty"));

        ops(ConflictResolver.OVERWRITE).copy(List.of(src.resolve("docs")), dst);

        assertEquals("1", read(dst.resolve("docs/one.txt")));
        assertEquals("2", read(dst.resolve("docs/sub/deep/two.txt")));
        assertTrue(Files.isDirectory(dst.resolve("docs/empty")));
        assertTrue(Files.exists(src.resolve("docs/sub/deep/two.txt")));
    }

    @Test
    void copyKeepsTheModificationTime() throws IOException {
        Path file = write(src.resolve("a.txt"), "x");
        Files.setLastModifiedTime(file, java.nio.file.attribute.FileTime.fromMillis(1_000_000_000_000L));

        ops(ConflictResolver.OVERWRITE).copy(List.of(file), dst);

        assertEquals(1_000_000_000_000L, Files.getLastModifiedTime(dst.resolve("a.txt")).toMillis());
    }

    @Test
    void conflictSkipKeepsTheExistingTarget() throws IOException {
        Path file = write(src.resolve("a.txt"), "new");
        write(dst.resolve("a.txt"), "old");

        ops(ConflictResolver.SKIP).copy(List.of(file), dst);

        assertEquals("old", read(dst.resolve("a.txt")));
    }

    @Test
    void conflictOverwriteReplacesTheTarget() throws IOException {
        Path file = write(src.resolve("a.txt"), "new");
        write(dst.resolve("a.txt"), "old content that is longer");

        ops(ConflictResolver.OVERWRITE).copy(List.of(file), dst);

        assertEquals("new", read(dst.resolve("a.txt")));
    }

    @Test
    void overwriteAllAsksOnlyOnce() throws IOException {
        List<Path> files = new ArrayList<>();
        for (String name : List.of("a.txt", "b.txt", "c.txt")) {
            files.add(write(src.resolve(name), "new"));
            write(dst.resolve(name), "old");
        }
        AtomicInteger questions = new AtomicInteger();

        ops((s, t) -> {
            questions.incrementAndGet();
            return ConflictChoice.OVERWRITE_ALL;
        }).copy(files, dst);

        assertEquals(1, questions.get());
        for (String name : List.of("a.txt", "b.txt", "c.txt")) {
            assertEquals("new", read(dst.resolve(name)));
        }
    }

    @Test
    void conflictCancelStopsTheOperation() throws IOException {
        Path a = write(src.resolve("a.txt"), "new");
        Path b = write(src.resolve("b.txt"), "new");
        write(dst.resolve("a.txt"), "old");

        FileOperations ops = ops((s, t) -> ConflictChoice.CANCEL);

        assertThrows(OperationCancelledException.class, () -> ops.copy(List.of(a, b), dst));
        assertEquals("old", read(dst.resolve("a.txt")));
        assertFalse(Files.exists(dst.resolve("b.txt")));
    }

    @Test
    void overwritesAReadOnlyTarget() throws IOException {
        Path file = write(src.resolve("a.txt"), "new");
        Path target = write(dst.resolve("a.txt"), "old");
        setReadOnly(target);

        ops(ConflictResolver.OVERWRITE).copy(List.of(file), dst);

        assertEquals("new", read(target));
    }

    @Test
    void refusesToCopyAFolderIntoItself() throws IOException {
        Path dir = Files.createDirectories(src.resolve("docs/inner"));

        assertThrows(IOException.class,
                () -> ops(ConflictResolver.OVERWRITE).copy(List.of(src.resolve("docs")), dir));
    }

    @Test
    void refusesToCopyOntoItself() throws IOException {
        Path file = write(src.resolve("a.txt"), "x");

        assertThrows(IOException.class, () -> ops(ConflictResolver.OVERWRITE).copy(List.of(file), src));
        assertEquals("x", read(file));
    }

    @Test
    void cancellingStopsWithoutLeavingPartialFiles() throws IOException {
        Path big = src.resolve("big.bin");
        Files.write(big, new byte[3 * 1024 * 1024]);
        CancelAfterFirstChunk progress = new CancelAfterFirstChunk();

        FileOperations ops = new FileOperations(progress, ConflictResolver.OVERWRITE);

        assertThrows(OperationCancelledException.class, () -> ops.copy(List.of(big), dst));
        assertFalse(Files.exists(dst.resolve("big.bin")));
    }

    @Test
    void reportsProgressUpToTheTotal() throws IOException {
        write(src.resolve("a.txt"), "12345");
        write(src.resolve("b.txt"), "123");
        RecordingProgress progress = new RecordingProgress();

        new FileOperations(progress, ConflictResolver.OVERWRITE)
                .copy(List.of(src.resolve("a.txt"), src.resolve("b.txt")), dst);

        assertEquals(8, progress.lastTotal);
        assertEquals(8, progress.lastDone);
    }

    // ---- move -----------------------------------------------------------------------------

    @Test
    void movesAFile() throws IOException {
        Path file = write(src.resolve("a.txt"), "hola");

        ops(ConflictResolver.OVERWRITE).move(List.of(file), dst);

        assertEquals("hola", read(dst.resolve("a.txt")));
        assertFalse(Files.exists(file));
    }

    @Test
    void movesADirectoryTree() throws IOException {
        Files.createDirectories(src.resolve("docs/sub"));
        write(src.resolve("docs/sub/a.txt"), "a");

        ops(ConflictResolver.OVERWRITE).move(List.of(src.resolve("docs")), dst);

        assertEquals("a", read(dst.resolve("docs/sub/a.txt")));
        assertFalse(Files.exists(src.resolve("docs")));
    }

    @Test
    void moveMergesIntoAnExistingFolderAndKeepsSkippedFiles() throws IOException {
        Files.createDirectories(src.resolve("docs"));
        write(src.resolve("docs/keep.txt"), "new");
        write(src.resolve("docs/moved.txt"), "m");
        Files.createDirectories(dst.resolve("docs"));
        write(dst.resolve("docs/keep.txt"), "old");

        ops(ConflictResolver.SKIP).move(List.of(src.resolve("docs")), dst);

        assertEquals("old", read(dst.resolve("docs/keep.txt")));
        assertEquals("m", read(dst.resolve("docs/moved.txt")));
        assertTrue(Files.exists(src.resolve("docs/keep.txt")), "skipped file stays in the source");
        assertFalse(Files.exists(src.resolve("docs/moved.txt")));
    }

    @Test
    void moveOverwritesWhenAsked() throws IOException {
        Path file = write(src.resolve("a.txt"), "new");
        write(dst.resolve("a.txt"), "old");

        ops(ConflictResolver.OVERWRITE).move(List.of(file), dst);

        assertEquals("new", read(dst.resolve("a.txt")));
        assertFalse(Files.exists(file));
    }

    // ---- delete ---------------------------------------------------------------------------

    @Test
    void deletesFilesAndFoldersRecursively() throws IOException {
        Path file = write(src.resolve("a.txt"), "x");
        Files.createDirectories(src.resolve("docs/sub"));
        write(src.resolve("docs/sub/b.txt"), "y");

        ops(ConflictResolver.OVERWRITE).delete(List.of(file, src.resolve("docs")));

        assertFalse(Files.exists(file));
        assertFalse(Files.exists(src.resolve("docs")));
        assertTrue(Files.exists(src));
    }

    @Test
    void deletesReadOnlyFiles() throws IOException {
        Path file = write(src.resolve("ro.txt"), "x");
        setReadOnly(file);

        ops(ConflictResolver.OVERWRITE).delete(List.of(file));

        assertFalse(Files.exists(file));
    }

    @Test
    void deleteIgnoresMissingPaths() throws IOException {
        ops(ConflictResolver.OVERWRITE).delete(List.of(src.resolve("missing")));
        assertTrue(Files.exists(src));
    }

    // ---- create directory -----------------------------------------------------------------

    @Test
    void createsADirectory() throws IOException {
        Path created = FileOperations.createDirectory(src, "  nueva  ");

        assertEquals(src.resolve("nueva"), created);
        assertTrue(Files.isDirectory(created));
    }

    @Test
    void rejectsInvalidDirectoryNames() {
        for (String bad : List.of("", "  ", "a/b", "a:b", "x?", "..")) {
            assertThrows(IOException.class, () -> FileOperations.createDirectory(src, bad), bad);
        }
    }

    @Test
    void rejectsAnExistingDirectory() throws IOException {
        Files.createDirectory(src.resolve("x"));
        assertThrows(FileAlreadyExistsException.class, () -> FileOperations.createDirectory(src, "x"));
    }

    // ---- helpers --------------------------------------------------------------------------

    private static FileOperations ops(ConflictResolver resolver) {
        return new FileOperations(ProgressListener.NONE, resolver);
    }

    private static Path write(Path file, String text) throws IOException {
        return Files.writeString(file, text);
    }

    private static String read(Path file) throws IOException {
        return Files.readString(file);
    }

    private static void setReadOnly(Path file) throws IOException {
        DosFileAttributeView view = Files.getFileAttributeView(file, DosFileAttributeView.class);
        if (view != null) {
            view.setReadOnly(true);
        } else {
            assertTrue(file.toFile().setReadOnly());
        }
    }

    private static final class CancelAfterFirstChunk implements ProgressListener {
        private boolean cancelled;

        @Override
        public void onProgress(Path current, long done, long total) {
            if (done > 0) {
                cancelled = true;
            }
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }
    }

    private static final class RecordingProgress implements ProgressListener {
        long lastDone;
        long lastTotal;

        @Override
        public void onProgress(Path current, long done, long total) {
            lastDone = done;
            lastTotal = total;
        }

        @Override
        public boolean isCancelled() {
            return false;
        }
    }
}
