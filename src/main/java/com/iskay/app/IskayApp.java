package com.iskay.app;

import com.iskay.ui.CommanderWindow;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** JavaFX entry point. For the executable JAR use {@link Launcher} instead. */
public class IskayApp extends Application {

    private final SettingsStore store = SettingsStore.inUserHome();
    private Settings settings;
    private CommanderWindow window;
    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        settings = store.load();
        List<String> args = getParameters().getUnnamed(); // optional: [leftDir] [rightDir]
        Path leftDir = args.size() > 0 ? Path.of(args.get(0)) : settings.leftDir();
        Path rightDir = args.size() > 1 ? Path.of(args.get(1)) : settings.rightDir();

        window = new CommanderWindow(stage, leftDir, rightDir, settings.width(), settings.height());
        window.setExternalPrograms(settings.viewer(), settings.editor());
        stage.setTitle(AppConfig.APP_NAME);
        stage.setScene(window.scene());
        restorePosition();
        stage.show();
        Platform.runLater(() -> window.focusPanel(window.leftPanel()));
    }

    /** Called by JavaFX after the last window closes (F10, Alt+F4 or the close button). */
    @Override
    public void stop() {
        if (window == null) {
            return;
        }
        boolean maximized = stage.isMaximized();
        Settings current = new Settings(
                window.leftPanel().currentDirectory(),
                window.rightPanel().currentDirectory(),
                maximized ? settings.width() : stage.getWidth(),   // keep the "normal" size
                maximized ? settings.height() : stage.getHeight(),
                maximized ? settings.x() : stage.getX(),
                maximized ? settings.y() : stage.getY(),
                maximized, settings.viewer(), settings.editor());
        try {
            store.save(current);
        } catch (IOException e) {
            System.err.println("No se pudo guardar la configuración: " + e.getMessage());
        }
    }

    private void restorePosition() {
        stage.setWidth(Math.max(600, settings.width()));   // saved values are window (not scene) size
        stage.setHeight(Math.max(400, settings.height()));
        double x = settings.x();
        double y = settings.y();
        // Only restore a position that is still on a connected monitor.
        if (!Double.isNaN(x) && !Double.isNaN(y)
                && !Screen.getScreensForRectangle(x, y, settings.width(), settings.height()).isEmpty()) {
            stage.setX(x);
            stage.setY(y);
        }
        stage.setMaximized(settings.maximized());
    }

    public static void main(String[] args) {
        launch(IskayApp.class, args);
    }
}
