package tr.edu.cinema.ui;

import javafx.scene.control.Dialog;

public final class DialogTheme {

    private DialogTheme() {
    }

    public static void apply(Dialog<?> dialog) {
        String stylesheet = DialogTheme.class
                .getResource("/styles/cinema.css")
                .toExternalForm();

        dialog.getDialogPane()
                .getStylesheets()
                .add(stylesheet);

        dialog.getDialogPane()
                .getStyleClass()
                .add("cinema-dialog-pane");
    }
}