package com.iskay.ui;

import com.iskay.model.FileEntry;
import com.iskay.ops.ConflictResolver;
import com.iskay.ops.ErrorMessages;
import com.iskay.ops.ExternalTools;
import com.iskay.ops.FileOperations;
import javafx.application.Platform;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/** What each function key does. */
final class CommanderActions {

    private static final int NAMES_IN_CONFIRMATION = 10;

    private final CommanderWindow window;
    private String viewer = "notepad.exe";
    private String editor = "notepad.exe";

    CommanderActions(CommanderWindow window) {
        this.window = window;
    }

    // ---- open / view / edit ---------------------------------------------------------------

    void openFile(Path file) {
        runExternal(() -> ExternalTools.openWithAssociatedApp(file), "No se pudo abrir el archivo", file);
    }

    /** Programs used by F3 and F4 (e.g. "notepad.exe" or a full path). */
    void setExternalPrograms(String viewer, String editor) {
        this.viewer = viewer;
        this.editor = editor;
    }

    void view() {
        openCurrentWith(viewer, "No se pudo abrir el visor");
    }

    void edit() {
        openCurrentWith(editor, "No se pudo abrir el editor");
    }

    private void openCurrentWith(String program, String errorHeader) {
        FileEntry entry = window.activePanel().current();
        if (entry == null || entry.directory()) {
            return; // like Total Commander: F3/F4 on a folder does nothing
        }
        runExternal(() -> ExternalTools.openWith(program, entry.path()), errorHeader + " (" + program + ")", entry.path());
    }

    // ---- F5 / F6 --------------------------------------------------------------------------

    void copy() {
        transfer(false);
    }

    void move() {
        transfer(true);
    }

    private void transfer(boolean move) {
        FilePanel source = window.activePanel();
        List<Path> items = source.targets();
        if (items.isEmpty()) {
            return;
        }
        Path target = window.otherPanel().currentDirectory();
        String verb = move ? "Mover" : "Copiar";
        if (target.equals(source.currentDirectory())) {
            Dialogs.error(stage(), verb, "El origen y el destino son la misma carpeta:\n" + target);
            window.focusActive();
            return;
        }
        if (!Dialogs.confirm(stage(), verb, verb + " " + describe(items) + " a:", target.toString())) {
            window.focusActive();
            return;
        }
        FxConflictResolver conflicts = new FxConflictResolver(stage());
        OperationRunner.run(window, move ? "Moviendo" : "Copiando", progress -> {
            FileOperations ops = new FileOperations(progress, conflicts);
            if (move) {
                ops.move(items, target);
            } else {
                ops.copy(items, target);
            }
        });
    }

    // ---- F7 / F8 / F10 --------------------------------------------------------------------

    void makeDirectory() {
        FilePanel panel = window.activePanel();
        Dialogs.askText(stage(), "Nueva carpeta", "Nombre de la nueva carpeta en\n" + panel.currentDirectory(), "")
                .ifPresent(name -> {
                    try {
                        Path created = FileOperations.createDirectory(panel.currentDirectory(), name);
                        panel.navigateTo(panel.currentDirectory(), created.getFileName().toString());
                        window.otherPanel().refresh(true);
                    } catch (IOException e) {
                        Dialogs.error(stage(), "No se pudo crear la carpeta", ErrorMessages.describe(e));
                    }
                });
        window.focusActive();
    }

    void delete() {
        List<Path> items = window.activePanel().targets();
        if (items.isEmpty()) {
            return;
        }
        String names = items.stream().limit(NAMES_IN_CONFIRMATION)
                .map(p -> "  " + p.getFileName()).collect(Collectors.joining("\n"));
        if (items.size() > NAMES_IN_CONFIRMATION) {
            names += "\n  … y " + (items.size() - NAMES_IN_CONFIRMATION) + " más";
        }
        if (!Dialogs.confirm(stage(), "Borrar", "¿Borrar " + describe(items) + "?\nLas carpetas se borran con todo su contenido.", names)) {
            window.focusActive();
            return;
        }
        OperationRunner.run(window, "Borrando", progress ->
                new FileOperations(progress, ConflictResolver.SKIP).delete(items)); // delete never conflicts
    }

    void exit() {
        stage().close();
    }

    // ---- helpers --------------------------------------------------------------------------

    private Stage stage() {
        return window.stage();
    }

    private static String describe(List<Path> items) {
        return items.size() == 1 ? "\"" + items.getFirst().getFileName() + "\"" : items.size() + " elementos";
    }

    /** Launching a program can block for a moment: do it on a background thread. */
    private void runExternal(IoAction action, String errorHeader, Path file) {
        Thread.ofPlatform().daemon().name("launcher").start(() -> {
            try {
                action.run();
            } catch (Exception e) {
                Platform.runLater(() -> Dialogs.error(stage(), errorHeader, file + "\n\n" + e.getMessage()));
            }
        });
    }

    @FunctionalInterface
    private interface IoAction {
        void run() throws Exception;
    }
}
