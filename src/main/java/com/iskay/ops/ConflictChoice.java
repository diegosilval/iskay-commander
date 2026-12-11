package com.iskay.ops;

/** Answer to "the target file already exists". */
public enum ConflictChoice {
    OVERWRITE,
    SKIP,
    OVERWRITE_ALL,
    CANCEL
}
