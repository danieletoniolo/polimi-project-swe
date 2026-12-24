package it.polimi.ingsw.view.gui.utils;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.util.List;

/**
 * The row of buttons along the bottom of a game screen.
 * <p>
 * Three screens filled it the same way: divide the bar by the number of buttons and bind each one
 * to that share. With six buttons the share was narrower than their labels, so what a button did
 * was cut off mid-word — "Confirm the chang…" — which is the one thing a button must not do.
 *
 * @author Daniele Toniolo
 */
public final class ActionBar {
    private ActionBar() {
    }

    /** As wide as a key gets, so that two of them do not stretch into slabs. */
    private static final double WIDEST = 330;

    /**
     * Puts the buttons in the bar, sharing it between them but never below what their labels need.
     *
     * @param bar     the row to fill
     * @param buttons what goes in it, in order
     */
    public static void fill(HBox bar, List<Button> buttons) {
        bar.setAlignment(Pos.CENTER);
        bar.setSpacing(16);
        bar.getChildren().clear();
        for (Button button : buttons) {
            // Never narrower than the label: the share is a maximum to grow into, not a size.
            button.setMinWidth(Region.USE_PREF_SIZE);
            button.setMaxWidth(WIDEST);
            button.setMinHeight(58);
            HBox.setHgrow(button, Priority.ALWAYS);
            bar.getChildren().add(button);
        }
    }
}
