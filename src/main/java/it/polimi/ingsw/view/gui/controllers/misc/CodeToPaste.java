package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.utils.I18n;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.WeakChangeListener;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.function.Predicate;

/**
 * Where the code somebody has sent goes. The player comes back to the game from a chat with it
 * copied, so if the clipboard holds one of the right kind it is put there without being asked.
 *
 * @author Daniele Toniolo
 */
final class CodeToPaste extends VBox {
    private final TextField field = new TextField();
    private final Predicate<String> belongs;

    /** What was there last. It is still on the clipboard, and it is not to come back by itself. */
    private String before = "";

    /** Held here because the window only holds it weakly: it outlives every dialog. */
    private final ChangeListener<Boolean> back = (_, _, focused) -> {
        if (focused && getScene() != null) {
            lookAtClipboard();
        }
    };

    /**
     * @param instruction what to paste here
     * @param belongs     what a code of the right kind looks like
     */
    CodeToPaste(String instruction, Predicate<String> belongs) {
        super(10);
        this.belongs = belongs;
        Label what = new Label(instruction);
        what.getStyleClass().add("gt-label");
        what.setWrapText(true);

        field.getStyleClass().add("gt-field");
        HBox.setHgrow(field, Priority.ALWAYS);
        Button paste = new Button(I18n.get("online.paste"));
        paste.getStyleClass().addAll("gt-outline", "gt-button-compact");
        paste.setPrefWidth(CodeToSend.BUTTON);
        paste.setOnAction(_ -> {
            String copied = Clipboard.getSystemClipboard().getString();
            if (copied != null) {
                field.setText(copied.strip());
            }
        });
        HBox row = new HBox(12, field, paste);
        row.setAlignment(Pos.CENTER_LEFT);
        getChildren().addAll(what, row);
    }

    /** Starts looking at the clipboard, now and whenever the player comes back to the window. */
    void watch(Window window) {
        lookAtClipboard();
        window.focusedProperty().addListener(new WeakChangeListener<>(back));
    }

    private void lookAtClipboard() {
        String copied = Clipboard.getSystemClipboard().getString();
        if (field.getText().isBlank() && !field.isDisabled() && belongs.test(copied) && !copied.strip().equals(before)) {
            field.setText(copied.strip());
        }
    }

    String text() {
        return field.getText();
    }

    void clear() {
        before = field.getText().strip();
        field.clear();
    }

    /** What Enter does in the field. */
    void onEnter(Runnable action) {
        field.setOnAction(_ -> action.run());
    }
}
