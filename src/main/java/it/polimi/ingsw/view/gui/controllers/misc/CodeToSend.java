package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.utils.I18n;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.DataFormat;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.Map;

/**
 * A code the player has to send to somebody: what to do with it, the code, and a button that
 * copies it. Nobody is going to type a hundred letters.
 *
 * @author Daniele Toniolo
 */
final class CodeToSend extends VBox {
    /** The same for copying and for pasting, one above the other. */
    static final double BUTTON = 120;

    /** What that leaves for the code in a dialog as wide as those two. */
    private static final double CODE = 440;

    private final Label code = new Label();
    private final Button copy = new Button(I18n.get("online.copy"));
    private final Label homeOnly = new Label(I18n.get("online.homeOnly"));

    CodeToSend(String instruction) {
        super(10);
        Label what = new Label(instruction);
        what.getStyleClass().add("gt-label");
        what.setWrapText(true);

        code.getStyleClass().add("gt-code");
        code.setWrapText(true);
        // Told how wide it is: left to itself it asks for one long line, and squeezes the button away.
        code.setPrefWidth(CODE);
        code.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(code, Priority.ALWAYS);

        copy.getStyleClass().addAll("gt-button", "gt-button-compact");
        copy.setPrefWidth(BUTTON);
        HBox row = new HBox(12, code, copy);
        row.setAlignment(Pos.CENTER_LEFT);

        homeOnly.getStyleClass().add("gt-warning");
        homeOnly.setWrapText(true);
        getChildren().addAll(what, row, homeOnly);
        clear();
    }

    /** Back to waiting for a code. */
    void clear() {
        code.setText(I18n.get("online.making"));
        copy.setDisable(true);
        warn(false);
    }

    /** @param enough whether it can be used from another network, if that is where it is going */
    void show(String text, boolean enough) {
        code.setText(text);
        copy.setDisable(false);
        copy.setOnAction(_ -> {
            Clipboard.getSystemClipboard().setContent(Map.of(DataFormat.PLAIN_TEXT, text));
            copy.setText(I18n.get("online.copied"));
            PauseTransition said = new PauseTransition(Duration.seconds(2));
            said.setOnFinished(_ -> copy.setText(I18n.get("online.copy")));
            said.play();
        });
        warn(!enough);
    }

    /** There is no code, and the reason is said elsewhere. */
    void none() {
        code.setText("—");
    }

    private void warn(boolean on) {
        homeOnly.setVisible(on);
        homeOnly.setManaged(on);
    }
}
