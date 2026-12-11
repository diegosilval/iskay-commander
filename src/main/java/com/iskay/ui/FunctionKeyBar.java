package com.iskay.ui;

import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;

/** Bottom bar with the F3..F10 buttons, like Total Commander. */
final class FunctionKeyBar extends HBox {

    FunctionKeyBar(CommanderActions actions) {
        getStyleClass().add("function-bar");
        getChildren().addAll(
                button("F3 Ver", actions::view),
                button("F4 Editar", actions::edit),
                button("F5 Copiar", actions::copy),
                button("F6 Mover", actions::move),
                button("F7 Nueva carpeta", actions::makeDirectory),
                button("F8 Borrar", actions::delete),
                button("F10 Salir", actions::exit));
    }

    private static Button button(String text, Runnable action) {
        Button b = new Button(text);
        b.setFocusTraversable(false); // keep the keyboard focus in the file panels
        b.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(b, Priority.ALWAYS);
        b.setOnAction(e -> action.run());
        return b;
    }
}
