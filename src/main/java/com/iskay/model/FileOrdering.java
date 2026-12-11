package com.iskay.model;

import java.util.Comparator;

/** Ordering rules of a Commander panel: ".." first, then directories, then files. */
public final class FileOrdering {

    /** Default order inside each group: by name, case-insensitive. */
    public static final Comparator<FileEntry> BY_NAME =
            Comparator.comparing(FileEntry::name, String.CASE_INSENSITIVE_ORDER);

    private FileOrdering() {
    }

    /**
     * Wraps the comparator chosen by the user (column header click) so that the groups
     * stay fixed. {@code columnOrder} may be null, which means "by name".
     */
    public static Comparator<FileEntry> withColumnOrder(Comparator<FileEntry> columnOrder) {
        Comparator<FileEntry> inner = columnOrder == null ? BY_NAME : columnOrder.thenComparing(BY_NAME);
        return Comparator.comparing((FileEntry e) -> !e.parentLink())
                .thenComparing(e -> !e.directory())
                .thenComparing(inner);
    }
}
