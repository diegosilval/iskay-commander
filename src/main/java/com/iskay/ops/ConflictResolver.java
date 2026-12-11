package com.iskay.ops;

import java.nio.file.Path;

/** Decides what to do when a copy/move target file already exists. */
@FunctionalInterface
public interface ConflictResolver {

    /** Always overwrites. */
    ConflictResolver OVERWRITE = (source, target) -> ConflictChoice.OVERWRITE;

    /** Always skips. */
    ConflictResolver SKIP = (source, target) -> ConflictChoice.SKIP;

    /** Called on the worker thread; may block while asking the user. */
    ConflictChoice resolve(Path source, Path target);
}
