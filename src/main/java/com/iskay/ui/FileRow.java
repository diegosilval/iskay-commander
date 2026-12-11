package com.iskay.ui;

import com.iskay.model.FileEntry;
import javafx.css.PseudoClass;
import javafx.scene.control.TableRow;
import javafx.scene.input.MouseButton;

/** Table row that shows the "marked" state and opens the entry on double click. */
final class FileRow extends TableRow<FileEntry> {

    private static final PseudoClass MARKED = PseudoClass.getPseudoClass("marked");
    private static final PseudoClass DIRECTORY = PseudoClass.getPseudoClass("directory");

    private final FilePanel panel;

    FileRow(FilePanel panel) {
        this.panel = panel;
        setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !isEmpty()) {
                panel.openCurrent();
            }
        });
    }

    @Override
    protected void updateItem(FileEntry item, boolean empty) {
        super.updateItem(item, empty);
        boolean filled = !empty && item != null;
        pseudoClassStateChanged(MARKED, filled && panel.isMarked(item));
        pseudoClassStateChanged(DIRECTORY, filled && item.directory());
    }
}
