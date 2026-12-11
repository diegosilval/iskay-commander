package com.iskay.ui;

import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.SplitPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import java.nio.file.Path;

/** Main window: two {@link FilePanel}s side by side and the function-key bar. */
public final class CommanderWindow {

    private static final String CSS = "/com/iskay/ui/commander.css";

    private final Stage stage;
    private final FilePanel left = new FilePanel();
    private final FilePanel right = new FilePanel();
    private final CommanderActions actions;
    private final Scene scene;
    private FilePanel active;

    public CommanderWindow(Stage stage, Path leftDir, Path rightDir, double width, double height) {
        this.stage = stage;
        this.actions = new CommanderActions(this);
        setUp(left, leftDir);
        setUp(right, rightDir);

        SplitPane split = new SplitPane(left, right);
        split.setDividerPositions(0.5);
        BorderPane root = new BorderPane(split);
        root.setBottom(new FunctionKeyBar(actions));

        scene = new Scene(root, width, height);
        scene.getStylesheets().add(getClass().getResource(CSS).toExternalForm());
        // Scene-level filter: runs before the focused TableView can swallow Tab or F-keys.
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleGlobalKey);
        // Track the focus owner (not Node.focused, which is false while the window is in the background).
        scene.focusOwnerProperty().addListener((obs, old, owner) -> {
            FilePanel panel = panelContaining(owner);
            if (panel != null) {
                activate(panel);
            }
        });
        activate(left);
    }

    /** Makes {@code panel} the active one and gives it the keyboard focus. */
    public void focusPanel(FilePanel panel) {
        activate(panel);
        panel.focusTable();
    }

    public Scene scene() {
        return scene;
    }

    public Stage stage() {
        return stage;
    }

    public FilePanel leftPanel() {
        return left;
    }

    public FilePanel rightPanel() {
        return right;
    }

    public FilePanel activePanel() {
        return active;
    }

    public FilePanel otherPanel() {
        return active == left ? right : left;
    }

    /** Gives keyboard focus to the active panel's table. */
    public void focusActive() {
        active.focusTable();
    }

    /** Programs launched by F3 (viewer) and F4 (editor). */
    public void setExternalPrograms(String viewer, String editor) {
        actions.setExternalPrograms(viewer, editor);
    }

    public void refreshBoth() {
        left.refresh(false);
        right.refresh(false);
    }

    private void setUp(FilePanel panel, Path dir) {
        panel.setOnError((header, message) -> Dialogs.error(stage, header, message));
        panel.setOnOpenFile(actions::openFile);
        if (!panel.navigateTo(dir, null)) {
            panel.navigateTo(Path.of(System.getProperty("user.home")), null);
        }
    }

    private FilePanel panelContaining(Node node) {
        for (Node n = node; n != null; n = n.getParent()) {
            if (n == left || n == right) {
                return (FilePanel) n;
            }
        }
        return null;
    }

    private void activate(FilePanel panel) {
        active = panel;
        left.setActive(panel == left);
        right.setActive(panel == right);
    }

    private void handleGlobalKey(KeyEvent e) {
        KeyCode code = e.getCode();
        if (code == KeyCode.TAB && !e.isControlDown() && !e.isAltDown()) {
            focusPanel(otherPanel());
            e.consume();
            return;
        }
        if (code == KeyCode.R && e.isShortcutDown()) {
            active.refresh(true);
            e.consume();
            return;
        }
        if (e.isControlDown() || e.isAltDown() || e.isShiftDown() || e.isMetaDown()) {
            return; // leave Alt+F4 and friends to the system
        }
        Runnable action = switch (code) {
            case F3 -> actions::view;
            case F4 -> actions::edit;
            case F5 -> actions::copy;
            case F6 -> actions::move;
            case F7 -> actions::makeDirectory;
            case F8, DELETE -> actions::delete;
            case F10 -> actions::exit;
            default -> null;
        };
        if (action != null) {
            e.consume();
            action.run();
        }
    }
}
