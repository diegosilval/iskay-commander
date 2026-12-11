package com.iskay.ops;

import java.nio.file.AccessDeniedException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystemException;
import java.nio.file.NoSuchFileException;
import java.util.Locale;

/** Turns exceptions into short messages for the user. */
public final class ErrorMessages {

    private ErrorMessages() {
    }

    public static String describe(Throwable error) {
        return switch (error) {
            case AccessDeniedException e -> "Acceso denegado (permisos insuficientes o archivo de solo lectura/en uso):\n" + e.getFile();
            case NoSuchFileException e -> "No existe:\n" + e.getFile();
            case FileAlreadyExistsException e -> "Ya existe:\n" + e.getFile();
            case DirectoryNotEmptyException e -> "La carpeta no está vacía:\n" + e.getFile();
            case FileSystemException e when isInUse(e) -> "El archivo está en uso por otro programa:\n" + e.getFile();
            case FileSystemException e -> e.getFile() + "\n\n" + (e.getReason() == null ? e.getMessage() : e.getReason());
            default -> error.getMessage() == null ? error.toString() : error.getMessage();
        };
    }

    private static boolean isInUse(FileSystemException e) {
        String reason = e.getReason() == null ? "" : e.getReason().toLowerCase(Locale.ROOT);
        return reason.contains("another process") || reason.contains("otro proceso");
    }
}
