package com.iskay.ui;

import com.iskay.model.DirectoryLister;
import com.iskay.model.FileEntry;
import com.iskay.model.FileOrdering;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.css.PseudoClass;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.skin.VirtualFlow;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** One side of the commander: drive selector, path field, file table and status line. */
public final class FilePanel extends VBox {

    private static final PseudoClass ACTIVE = PseudoClass.getPseudoClass("active-panel");

    private final ComboBox<Path> drives = new ComboBox<>();
    private final TextField pathField = new TextField();
    private final TableView<FileEntry> table = new TableView<>();
    private final Label status = new Label();
    private final ObservableList<FileEntry> items = FXCollections.observableArrayList();
    private final Set<Path> marked = new HashSet<>();

    private Path currentDir;
    private boolean updatingDrives;
    private Consumer<Path> onOpenFile = p -> { };
    private BiConsumer<String, String> onError = (header, msg) -> { };

    public FilePanel() {
        getStyleClass().add("file-panel");
        buildDriveBar();
        buildTable();
        status.getStyleClass().add("status-line");
        status.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(table, Priority.ALWAYS);
        getChildren().addAll(new HBox(4, drives, pathField), table, status);
    }

    // ---- wiring ---------------------------------------------------------------------------

    /** Called when the user opens a regular file (Enter or double click). */
    public void setOnOpenFile(Consumer<Path> handler) {
        this.onOpenFile = handler;
    }

    /** Called with (header, message) when navigation fails. */
    public void setOnError(BiConsumer<String, String> handler) {
        this.onError = handler;
    }

    public void setActive(boolean active) {
        pseudoClassStateChanged(ACTIVE, active);
    }

    public void focusTable() {
        table.requestFocus();
    }

    public Path currentDirectory() {
        return currentDir;
    }

    // ---- navigation -----------------------------------------------------------------------

    /** Shows {@code dir} and puts the cursor on {@code focusName} (or the first row). */
    public boolean navigateTo(Path dir, String focusName) {
        Path target = dir.toAbsolutePath().normalize();
        List<FileEntry> list;
        try {
            list = DirectoryLister.list(target);
        } catch (IOException | SecurityException e) {
            onError.accept("No se puede abrir la carpeta", target + "\n\n" + e.getMessage());
            restorePathField();
            return false;
        }
        currentDir = target;
        marked.clear();
        list.sort(FileOrdering.withColumnOrder(columnComparator()));
        items.setAll(list);
        pathField.setText(target.toString());
        showDrive(target.getRoot());
        moveCursorTo(focusName);
        updateStatus();
        return true;
    }

    /** Re-reads the current directory, keeping cursor (and marks, if asked). */
    public void refresh(boolean keepMarks) {
        if (currentDir == null) {
            return;
        }
        FileEntry cursor = current();
        int cursorIndex = table.getSelectionModel().getSelectedIndex();
        Set<Path> oldMarks = new HashSet<>(marked);
        Path dir = nearestExisting(currentDir);
        boolean sameDir = dir.equals(currentDir);
        String focus = cursor == null ? null : cursor.name();
        if (!navigateTo(dir, focus)) {
            return;
        }
        FileEntry now = current();
        if (sameDir && (now == null || !now.name().equalsIgnoreCase(focus))) {
            selectRow(Math.min(Math.max(cursorIndex, 0), items.size() - 1)); // entry gone: stay in place
        }
        if (keepMarks) {
            items.stream().map(FileEntry::path).filter(oldMarks::contains).forEach(marked::add);
            table.refresh();
            updateStatus();
        }
    }

    public void goUp() {
        if (currentDir != null && currentDir.getParent() != null) {
            Path from = currentDir.getFileName();
            navigateTo(currentDir.getParent(), from == null ? null : from.toString());
        }
    }

    /** Enter / double click: enter directories, open files. */
    public void openCurrent() {
        FileEntry entry = current();
        if (entry == null) {
            return;
        }
        if (entry.parentLink()) {
            goUp();
        } else if (entry.directory()) {
            navigateTo(entry.path(), null);
        } else {
            onOpenFile.accept(entry.path());
        }
    }

    // ---- cursor and marks -----------------------------------------------------------------

    /** Row under the cursor, or null. */
    public FileEntry current() {
        return table.getSelectionModel().getSelectedItem();
    }

    /** Insert / Space: toggles the mark of the current row and moves the cursor down. */
    public void toggleMarkAndAdvance() {
        FileEntry entry = current();
        if (entry == null) {
            return;
        }
        if (!entry.parentLink() && !marked.remove(entry.path())) {
            marked.add(entry.path());
        }
        int next = Math.min(table.getSelectionModel().getSelectedIndex() + 1, items.size() - 1);
        selectRow(next);
        table.refresh();
        updateStatus();
    }

    public boolean isMarked(FileEntry entry) {
        return marked.contains(entry.path());
    }

    /** Marked entries in display order, or the entry under the cursor when nothing is marked. */
    public List<Path> targets() {
        List<Path> result = new ArrayList<>();
        for (FileEntry e : items) {
            if (marked.contains(e.path())) {
                result.add(e.path());
            }
        }
        FileEntry entry = current();
        if (result.isEmpty() && entry != null && !entry.parentLink()) {
            result.add(entry.path());
        }
        return result;
    }

    // ---- building -------------------------------------------------------------------------

    private void buildDriveBar() {
        drives.getStyleClass().add("drive-box");
        drives.setFocusTraversable(false);
        drives.setConverter(new StringConverter<>() {
            @Override
            public String toString(Path p) {
                return p == null ? "" : p.toString();
            }

            @Override
            public Path fromString(String s) {
                return Path.of(s);
            }
        });
        reloadDrives();
        drives.setOnShowing(e -> reloadDrives());
        drives.valueProperty().addListener((obs, old, root) -> {
            if (!updatingDrives && root != null && !root.equals(old)) {
                if (!navigateTo(root, null)) {
                    showDrive(currentDir == null ? null : currentDir.getRoot());
                }
                table.requestFocus();
            }
        });

        pathField.getStyleClass().add("path-field");
        pathField.setFocusTraversable(false);
        HBox.setHgrow(pathField, Priority.ALWAYS);
        pathField.setOnAction(e -> navigateFromPathField());
        pathField.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                restorePathField();
                table.requestFocus();
                e.consume();
            }
        });
    }

    private void buildTable() {
        table.setItems(items);
        table.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getColumns().setAll(FileColumns.create());
        table.setRowFactory(tv -> new FileRow(this));
        table.setSortPolicy(tv -> {
            FileEntry cursor = current();
            FXCollections.sort(items, FileOrdering.withColumnOrder(columnComparator()));
            if (cursor != null) {
                selectRow(items.indexOf(cursor));
            }
            return true;
        });
        table.setPlaceholder(new Label("(carpeta vacía)"));
        // TableView consumes Enter, Space and Backspace itself: intercept them first.
        table.addEventFilter(KeyEvent.KEY_PRESSED, this::handleTableKey);
    }

    private void handleTableKey(KeyEvent e) {
        if (e.isControlDown() || e.isAltDown() || e.isMetaDown()) {
            return;
        }
        switch (e.getCode()) {
            case ENTER -> openCurrent();
            case BACK_SPACE -> goUp();
            case SPACE, INSERT -> toggleMarkAndAdvance();
            default -> {
                return;
            }
        }
        e.consume();
    }

    // ---- helpers --------------------------------------------------------------------------

    private java.util.Comparator<FileEntry> columnComparator() {
        return table.getSortOrder().isEmpty() ? null : table.getComparator();
    }

    private void navigateFromPathField() {
        String text = pathField.getText().strip().replace("\"", "");
        Path target;
        try {
            target = Path.of(text);
        } catch (RuntimeException e) {
            onError.accept("Ruta no válida", text);
            restorePathField();
            return;
        }
        if (Files.isDirectory(target)) {
            navigateTo(target, null);
        } else if (Files.isRegularFile(target) && target.toAbsolutePath().getParent() != null) {
            navigateTo(target.toAbsolutePath().getParent(), target.getFileName().toString());
        } else {
            onError.accept("La ruta no existe", text);
            restorePathField();
            return;
        }
        table.requestFocus();
    }

    private void moveCursorTo(String name) {
        int index = 0;
        if (name != null) {
            for (int i = 0; i < items.size(); i++) {
                if (items.get(i).name().equalsIgnoreCase(name)) {
                    index = i;
                    break;
                }
            }
        }
        if (!items.isEmpty()) {
            selectRow(index);
        }
    }

    private void selectRow(int index) {
        if (index < 0 || index >= items.size()) {
            return;
        }
        table.getSelectionModel().clearAndSelect(index);
        table.getFocusModel().focus(index);
        if (table.lookup(".virtual-flow") instanceof VirtualFlow<?> flow) {
            flow.scrollTo(index); // minimal scroll, unlike TableView.scrollTo
        } else {
            table.scrollTo(index);
        }
    }

    private void updateStatus() {
        int files = 0;
        int dirs = 0;
        long bytes = 0;
        int totalFiles = 0;
        int totalDirs = 0;
        for (FileEntry e : items) {
            if (e.parentLink()) {
                continue;
            }
            boolean isMarked = marked.contains(e.path());
            if (e.directory()) {
                totalDirs++;
                dirs += isMarked ? 1 : 0;
            } else {
                totalFiles++;
                if (isMarked) {
                    files++;
                    bytes += e.size();
                }
            }
        }
        status.setText(String.format("%d archivos, %d carpetas, %,d KB seleccionados   (de %d archivos, %d carpetas)",
                files, dirs, (bytes + 1023) / 1024, totalFiles, totalDirs));
    }

    private void reloadDrives() {
        Path selected = drives.getValue();
        updatingDrives = true;
        drives.getItems().setAll(Arrays.stream(File.listRoots()).map(File::toPath).toList());
        drives.setValue(selected);
        updatingDrives = false;
    }

    private void showDrive(Path root) {
        updatingDrives = true;
        if (root != null && !drives.getItems().contains(root)) {
            drives.getItems().add(root);
        }
        drives.setValue(root);
        updatingDrives = false;
    }

    private void restorePathField() {
        pathField.setText(currentDir == null ? "" : currentDir.toString());
    }

    private static Path nearestExisting(Path dir) {
        Path p = dir;
        while (p != null && !Files.isDirectory(p)) {
            p = p.getParent();
        }
        return p == null ? dir.getRoot() : p;
    }
}
