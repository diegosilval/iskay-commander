package com.iskay.ui;

import com.iskay.ops.ConflictChoice;
import com.iskay.ops.ConflictResolver;
import javafx.application.Platform;
import javafx.stage.Window;

import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

/**
 * Asks the user about an existing target. Called on the worker thread: it shows the dialog
 * on the JavaFX thread and blocks only the worker until there is an answer.
 */
final class FxConflictResolver implements ConflictResolver {

    private final Window owner;

    FxConflictResolver(Window owner) {
        this.owner = owner;
    }

    @Override
    public ConflictChoice resolve(Path source, Path target) {
        FutureTask<ConflictChoice> question = new FutureTask<>(() -> Dialogs.askConflict(owner, source, target));
        Platform.runLater(question);
        try {
            return question.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ConflictChoice.CANCEL;
        } catch (ExecutionException e) {
            return ConflictChoice.CANCEL;
        }
    }
}
