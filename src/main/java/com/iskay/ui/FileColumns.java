package com.iskay.ui;

import com.iskay.model.FileEntry;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

import java.text.NumberFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/** Builds the four columns of a file table: Nombre, Ext, Tamaño, Fecha. */
final class FileColumns {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(ZoneId.systemDefault());

    private FileColumns() {
    }

    static List<TableColumn<FileEntry, ?>> create() {
        TableColumn<FileEntry, String> name = textColumn("Nombre", FileEntry::displayName, 260);
        TableColumn<FileEntry, String> ext = textColumn("Ext", FileEntry::extension, 55);
        TableColumn<FileEntry, FileEntry> size = entryColumn("Tamaño", FileColumns::formatSize,
                Comparator.comparingLong(FileEntry::size), 95);
        size.getStyleClass().add("number-column");
        TableColumn<FileEntry, FileEntry> date = entryColumn("Fecha", e -> DATE.format(Instant.ofEpochMilli(e.modifiedMillis())),
                Comparator.comparingLong(FileEntry::modifiedMillis), 125);
        return List.of(name, ext, size, date);
    }

    private static TableColumn<FileEntry, String> textColumn(String title, Function<FileEntry, String> value, double width) {
        TableColumn<FileEntry, String> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(value.apply(c.getValue())));
        col.setComparator(String.CASE_INSENSITIVE_ORDER);
        col.setPrefWidth(width);
        return col;
    }

    private static TableColumn<FileEntry, FileEntry> entryColumn(String title, Function<FileEntry, String> format,
                                                                 Comparator<FileEntry> order, double width) {
        TableColumn<FileEntry, FileEntry> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        col.setComparator(order);
        col.setPrefWidth(width);
        col.setCellFactory(c -> new TableCell<>() {
            @Override
            protected void updateItem(FileEntry item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : format.apply(item));
            }
        });
        return col;
    }

    private static String formatSize(FileEntry e) {
        return e.directory() ? "<DIR>" : NumberFormat.getIntegerInstance().format(e.size());
    }
}
