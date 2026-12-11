package com.iskay.ui;

import com.iskay.ops.ErrorMessages;
import com.iskay.ops.OperationCancelledException;
import com.iskay.ops.ProgressListener;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.util.Duration;

import java.nio.file.Path;

/** Runs a file operation on a background thread with a cancellable progress dialog. */
final class OperationRunner {

    /** The work to run; it receives the progress/cancel channel. */
    @FunctionalInterface
    interface Work {
        void run(ProgressListener progress) throws Exception;
    }

    private OperationRunner() {
    }

    /** Starts {@code work}; when it ends (ok, error or cancelled) both panels are refreshed. */
    static void run(CommanderWindow window, String title, Work work) {
        FileTask task = new FileTask(work);
        ProgressDialog dialog = new ProgressDialog(window.stage(), title, task);

        // Only show the dialog for operations that are not instantaneous: avoids flicker.
        PauseTransition delay = new PauseTransition(Duration.millis(300));
        delay.setOnFinished(e -> {
            if (!task.finished) {
                dialog.show();
            }
        });

        task.onFinished = error -> {
            task.finished = true;
            delay.stop();
            dialog.close();
            window.refreshBoth();
            window.focusActive();
            if (error != null) {
                Dialogs.error(window.stage(), title + ": no se pudo completar", ErrorMessages.describe(error));
            }
        };

        Thread worker = new Thread(task, "file-operation");
        worker.setDaemon(true);
        delay.play();
        worker.start();
    }

    /**
     * The Task itself is the {@link ProgressListener}: updateMessage/updateProgress are
     * thread-safe and coalesced, and the dialog binds to them.
     */
    private static final class FileTask extends Task<Void> implements ProgressListener {
        private final Work work;
        private java.util.function.Consumer<Throwable> onFinished;
        private boolean finished; // read and written on the FX thread only

        FileTask(Work work) {
            this.work = work;
        }

        @Override
        protected Void call() {
            Throwable error = null;
            try {
                work.run(this);
            } catch (OperationCancelledException e) {
                // user cancelled: not an error
            } catch (Throwable e) {
                error = isCancelled() ? null : e;
            }
            // Report when the worker has really stopped (Task.cancel() flips state earlier).
            Throwable result = error;
            Platform.runLater(() -> onFinished.accept(result));
            return null;
        }

        @Override
        public void onProgress(Path current, long done, long total) {
            updateMessage(current.toString());
            if (total > 0) {
                updateProgress(done, total);
            } else {
                updateProgress(-1, 1);
            }
        }
    }
}
