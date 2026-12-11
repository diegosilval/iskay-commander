package com.iskay.ui;

import javafx.concurrent.Task;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Modal window bound to a Task: current file, progress bar and a Cancel button. */
final class ProgressDialog {

    private final Stage stage = new Stage();

    ProgressDialog(Window owner, String title, Task<?> task) {
        Label current = new Label();
        current.getStyleClass().add("current-file");
        current.setTextOverrun(OverrunStyle.LEADING_ELLIPSIS);
        current.setPrefWidth(460);
        current.textProperty().bind(task.messageProperty());

        ProgressBar bar = new ProgressBar();
        bar.setPrefWidth(460);
        bar.progressProperty().bind(task.progressProperty());

        Button cancel = new Button("Cancelar");
        cancel.setCancelButton(true);
        cancel.setOnAction(e -> {
            cancel.setDisable(true);
            cancel.setText("Cancelando…");
            task.cancel(false); // the worker notices it between chunks and cleans up
        });
        HBox buttons = new HBox(cancel);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox root = new VBox(new Label(title), current, bar, buttons);
        root.getStyleClass().add("progress-dialog");

        Scene scene = new Scene(root);
        scene.getStylesheets().addAll(owner.getScene().getStylesheets());
        stage.setScene(scene);
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(title);
        stage.setResizable(false);
        stage.setOnCloseRequest(e -> {
            e.consume(); // closing the window means "cancel"; it closes when the worker stops
            cancel.fire();
        });
    }

    void show() {
        stage.show();
    }

    void close() {
        stage.close();
    }
}
