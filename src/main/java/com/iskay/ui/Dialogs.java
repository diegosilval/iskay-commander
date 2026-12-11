package com.iskay.ui;

import com.iskay.ops.ConflictChoice;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Window;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/** Small helpers around JavaFX dialogs. Must be called on the JavaFX thread. */
public final class Dialogs {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private Dialogs() {
    }

    public static void error(Window owner, String header, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
        prepare(alert, owner, "Error", header);
        alert.showAndWait();
    }

    public static void info(Window owner, String header, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        prepare(alert, owner, "Iskay Commander", header);
        alert.showAndWait();
    }

    /** Returns true when the user accepts. */
    public static boolean confirm(Window owner, String title, String header, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL);
        prepare(alert, owner, title, header);
        return alert.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    /** Asks for a line of text; empty when cancelled or blank. */
    public static Optional<String> askText(Window owner, String title, String header, String initial) {
        TextInputDialog dialog = new TextInputDialog(initial);
        dialog.initOwner(owner);
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        return dialog.showAndWait().map(String::strip).filter(s -> !s.isEmpty());
    }

    /** "The target exists": Sobrescribir / Omitir / Sobrescribir todos / Cancelar. */
    public static ConflictChoice askConflict(Window owner, Path source, Path target) {
        ButtonType overwrite = new ButtonType("Sobrescribir", ButtonBar.ButtonData.YES);
        ButtonType skip = new ButtonType("Omitir", ButtonBar.ButtonData.NO);
        ButtonType overwriteAll = new ButtonType("Sobrescribir todos", ButtonBar.ButtonData.OTHER);
        ButtonType cancel = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);

        String message = "Destino:  " + target + "\n" + describe(target)
                + "\n\nOrigen:   " + source + "\n" + describe(source);
        Alert alert = new Alert(Alert.AlertType.WARNING, message, overwrite, skip, overwriteAll, cancel);
        prepare(alert, owner, "El archivo ya existe", "El archivo ya existe en el destino. ¿Qué desea hacer?");

        ButtonType answer = alert.showAndWait().orElse(cancel);
        if (answer == overwrite) {
            return ConflictChoice.OVERWRITE;
        } else if (answer == skip) {
            return ConflictChoice.SKIP;
        } else if (answer == overwriteAll) {
            return ConflictChoice.OVERWRITE_ALL;
        }
        return ConflictChoice.CANCEL;
    }

    private static String describe(Path file) {
        try {
            return String.format("          %,d bytes, %s", Files.size(file),
                    DATE.format(Files.getLastModifiedTime(file).toInstant()));
        } catch (IOException e) {
            return "";
        }
    }

    static void prepare(Alert alert, Window owner, String title, String header) {
        alert.initOwner(owner);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setResizable(true);
    }
}
