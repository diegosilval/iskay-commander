package com.iskay.ops;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AccessDeniedException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.DosFileAttributeView;
import java.util.List;

/**
 * Copy, move, delete and create directories. No JavaFX here: progress, cancellation and
 * overwrite questions go through {@link ProgressListener} and {@link ConflictResolver}.
 * One instance runs one operation (it remembers "overwrite all").
 */
public final class FileOperations {

    private static final int BUFFER_SIZE = 1 << 20;
    private static final String INVALID_NAME_CHARS = "<>:\"/\\|?*";

    private final ProgressListener progress;
    private final ConflictResolver conflicts;
    private boolean overwriteAll;
    private long done;
    private long total;

    public FileOperations(ProgressListener progress, ConflictResolver conflicts) {
        this.progress = progress;
        this.conflicts = conflicts;
    }

    // ---- public operations ----------------------------------------------------------------

    /** Copies files and directories (recursively) into {@code targetDir}. */
    public void copy(List<Path> sources, Path targetDir) throws IOException {
        transfer(sources, targetDir, false);
    }

    /** Moves files and directories into {@code targetDir}; across drives it copies and deletes. */
    public void move(List<Path> sources, Path targetDir) throws IOException {
        transfer(sources, targetDir, true);
    }

    /** Deletes files and directories (recursively). Symbolic links are removed, not followed. */
    public void delete(List<Path> paths) throws IOException {
        done = 0;
        total = TreeStats.count(paths).entries();
        for (Path path : paths) {
            if (!Files.exists(path, LinkOption.NOFOLLOW_LINKS)) {
                continue;
            }
            Files.walkFileTree(path, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                    deleteEntry(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                    if (exc != null) {
                        throw exc;
                    }
                    deleteEntry(dir);
                    return FileVisitResult.CONTINUE;
                }
            });
        }
    }

    /** Creates {@code parent/name}. Rejects names Windows does not allow. */
    public static Path createDirectory(Path parent, String name) throws IOException {
        String clean = name == null ? "" : name.strip();
        if (clean.isEmpty() || clean.equals(".") || clean.equals("..")
                || clean.chars().anyMatch(c -> c < 32 || INVALID_NAME_CHARS.indexOf(c) >= 0)) {
            throw new IOException("Nombre de carpeta no válido: \"" + name + "\"\nNo puede contener " + INVALID_NAME_CHARS);
        }
        return Files.createDirectory(parent.resolve(clean));
    }

    // ---- copy / move ----------------------------------------------------------------------

    private void transfer(List<Path> sources, Path targetDir, boolean move) throws IOException {
        if (!Files.isDirectory(targetDir)) {
            throw new IOException("La carpeta de destino no existe:\n" + targetDir);
        }
        done = 0;
        total = TreeStats.count(sources).bytes();
        for (Path source : sources) {
            Path target = targetDir.resolve(source.getFileName().toString());
            checkNotIntoItself(source, target);
            if (move && tryRenameWholeTree(source, target)) {
                continue;
            }
            transferTree(source, target, move);
        }
    }

    private static void checkNotIntoItself(Path source, Path target) throws IOException {
        Path src = source.toAbsolutePath().normalize();
        Path dst = target.toAbsolutePath().normalize();
        if (src.equals(dst)) {
            throw new IOException("El origen y el destino son el mismo:\n" + src);
        }
        if (Files.isDirectory(src, LinkOption.NOFOLLOW_LINKS) && dst.startsWith(src)) {
            throw new IOException("No se puede copiar o mover una carpeta dentro de sí misma:\n" + src);
        }
    }

    /** Fast path for moves on the same drive when nothing is in the way: a single rename. */
    private boolean tryRenameWholeTree(Path source, Path target) {
        if (!sameDrive(source, target) || Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            return false;
        }
        try {
            long bytes = TreeStats.count(List.of(source)).bytes();
            checkCancelled();
            progress.onProgress(source, done, total);
            Files.move(source, target);
            done += bytes;
            progress.onProgress(source, done, total);
            return true;
        } catch (IOException e) {
            return false; // fall back to the file-by-file path, which reports precise errors
        }
    }

    private void transferTree(Path sourceRoot, Path targetRoot, boolean move) throws IOException {
        Files.walkFileTree(sourceRoot, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                checkCancelled();
                Path target = targetRoot.resolve(sourceRoot.relativize(dir).toString());
                if (Files.exists(target, LinkOption.NOFOLLOW_LINKS) && !Files.isDirectory(target)) {
                    throw new IOException("Ya existe un archivo con el nombre de la carpeta:\n" + target);
                }
                Files.createDirectories(target);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Path target = targetRoot.resolve(sourceRoot.relativize(file).toString());
                transferFile(file, target, attrs.size(), move);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                if (exc != null) {
                    throw exc;
                }
                if (move) {
                    deleteIfEmpty(dir); // skipped files keep their folder alive
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void transferFile(Path source, Path target, long size, boolean move) throws IOException {
        checkCancelled();
        progress.onProgress(source, done, total);
        if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.isDirectory(target)) {
                throw new IOException("Ya existe una carpeta con el nombre del archivo:\n" + target);
            }
            if (!askOverwrite(source, target)) {
                done += size;
                return;
            }
            clearReadOnly(target);
        }
        if (move) {
            moveFile(source, target, size);
        } else {
            copyFile(source, target);
        }
    }

    /** Returns false to skip the file; throws when the user cancels. */
    private boolean askOverwrite(Path source, Path target) {
        if (overwriteAll) {
            return true;
        }
        return switch (conflicts.resolve(source, target)) {
            case OVERWRITE -> true;
            case OVERWRITE_ALL -> overwriteAll = true;
            case SKIP -> false;
            case CANCEL -> throw new OperationCancelledException();
        };
    }

    private void moveFile(Path source, Path target, long size) throws IOException {
        if (sameDrive(source, target)) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
            done += size;
            progress.onProgress(source, done, total);
        } else {
            copyFile(source, target);
            deleteWithRetry(source);
        }
    }

    /** Copies in chunks so that progress is smooth and big files can be cancelled. */
    private void copyFile(Path source, Path target) throws IOException {
        boolean finished = false;
        try (InputStream in = Files.newInputStream(source);
             OutputStream out = Files.newOutputStream(target)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = in.read(buffer)) > 0) {
                checkCancelled();
                out.write(buffer, 0, read);
                done += read;
                progress.onProgress(source, done, total);
            }
            finished = true;
        } finally {
            if (!finished) {
                Files.deleteIfExists(target); // never leave half-copied files behind
            }
        }
        Files.setLastModifiedTime(target, Files.getLastModifiedTime(source));
    }

    // ---- delete helpers -------------------------------------------------------------------

    private void deleteEntry(Path path) throws IOException {
        checkCancelled();
        progress.onProgress(path, done, total);
        deleteWithRetry(path);
        done++;
        progress.onProgress(path, done, total);
    }

    /** Windows refuses to delete read-only files: clear the flag and try again. */
    private static void deleteWithRetry(Path path) throws IOException {
        try {
            Files.delete(path);
        } catch (AccessDeniedException e) {
            if (!clearReadOnly(path)) {
                throw e;
            }
            Files.delete(path);
        }
    }

    private static void deleteIfEmpty(Path dir) throws IOException {
        try {
            deleteWithRetry(dir);
        } catch (DirectoryNotEmptyException e) {
            // keeps skipped files
        }
    }

    private static boolean clearReadOnly(Path path) throws IOException {
        DosFileAttributeView view = Files.getFileAttributeView(path, DosFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);
        if (view == null || !view.readAttributes().isReadOnly()) {
            return false;
        }
        view.setReadOnly(false);
        return true;
    }

    // ---- misc -----------------------------------------------------------------------------

    private void checkCancelled() {
        if (progress.isCancelled() || Thread.currentThread().isInterrupted()) {
            throw new OperationCancelledException();
        }
    }

    private static boolean sameDrive(Path a, Path b) {
        Path ra = a.toAbsolutePath().getRoot();
        Path rb = b.toAbsolutePath().getRoot();
        return ra != null && rb != null && ra.toString().equalsIgnoreCase(rb.toString());
    }
}
