package com.iskay.ops;

import java.nio.file.Path;

/** Receives progress from a {@link FileOperations} run and tells it when to stop. */
public interface ProgressListener {

    /** Does nothing and never cancels. Handy for tests. */
    ProgressListener NONE = new ProgressListener() {
        @Override
        public void onProgress(Path current, long done, long total) {
        }

        @Override
        public boolean isCancelled() {
            return false;
        }
    };

    /**
     * @param current file being processed
     * @param done    work done so far (bytes for copy/move, entries for delete)
     * @param total   total work in the same unit (0 when unknown or empty)
     */
    void onProgress(Path current, long done, long total);

    /** Polled often; returning true makes the operation stop with {@link OperationCancelledException}. */
    boolean isCancelled();
}
