package it.polimi.ingsw.view.gui.controllers.misc;

import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.utils.Assets;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * What the game has to say, sliding in at the top of the window.
 * <p>
 * Each message used to be a window of its own nine hundred pixels wide, opened on top of the last
 * one, so that of two messages only the second could be read. They are part of the scene now, one
 * below the other, and they follow the player from screen to screen: the news is usually about the
 * very thing that changed the screen.
 */
public final class MessageController {
    private static final Duration STAYS = Duration.seconds(5);
    private static final Duration SLIDE = Duration.millis(260);

    /** More than this and the oldest goes: a wall of messages is not read. */
    private static final int MOST = 4;

    private static final double WIDTH = 560;

    /** The messages on show, newest last. There is one window, so there is one of these. */
    private static final VBox STACK = new VBox(10);

    private static Scene followed;

    static {
        STACK.setAlignment(Pos.TOP_CENTER);
        STACK.setMaxSize(WIDTH, Region.USE_PREF_SIZE);
        // Only the messages themselves are in the way of a click, not the gaps between them.
        STACK.setPickOnBounds(false);
        StackPane.setAlignment(STACK, Pos.TOP_CENTER);
        StackPane.setMargin(STACK, new Insets(16, 0, 0, 0));
    }

    private MessageController() {
    }

    /**
     * Displays an informational message.
     *
     * @param message what to say
     */
    public static void showInfoMessage(String message) {
        show(message, false);
    }

    /**
     * Displays an error message.
     *
     * @param message what went wrong
     */
    public static void showErrorMessage(String message) {
        // Every refusal the server sends is shown here, so this is the one place to be heard.
        Sounds.play(Sound.REFUSED);
        show(message, true);
    }

    private static void show(String message, boolean error) {
        // Said again, it takes the place of when it was said before: four of the same are no clearer than one.
        STACK.getChildren().removeIf(toast -> message.equals(toast.getUserData()));

        Scene scene = GuiManager.getScene();
        if (scene != followed) {
            followed = scene;
            scene.rootProperty().addListener((_, _, root) -> settleOn(root));
        }
        settleOn(scene.getRoot());

        HBox toast = toast(message, error);
        toast.setUserData(message);
        STACK.getChildren().add(toast);
        if (STACK.getChildren().size() > MOST) {
            STACK.getChildren().removeFirst();
        }

        toast.setTranslateY(-70);
        toast.setOpacity(0);
        move(toast, 0, 1, Interpolator.SPLINE(0.16, 1, 0.3, 1)).play();

        PauseTransition stay = new PauseTransition(STAYS);
        stay.setOnFinished(_ -> leave(toast));
        toast.setOnMouseClicked(_ -> leave(toast));
        stay.play();
    }

    /** Puts the messages over that screen, taking them off the one before. */
    private static void settleOn(Parent root) {
        if (root instanceof StackPane pane && STACK.getParent() != pane) {
            if (STACK.getParent() instanceof StackPane before) {
                before.getChildren().remove(STACK);
            }
            pane.getChildren().add(STACK);
        }
        STACK.toFront();
    }

    /**
     * One message, as it looks.
     *
     * @param message what it says
     * @param error   whether something was refused
     */
    public static HBox toast(String message, boolean error) {
        ImageView icon = new ImageView(Assets.image(error ? "/image/misc/warning.png" : "/image/misc/info.png"));
        icon.setFitWidth(30);
        icon.setFitHeight(30);
        icon.setPreserveRatio(true);

        Label text = new Label(message);
        text.getStyleClass().add("gt-label");
        text.setWrapText(true);
        text.setMinHeight(Region.USE_PREF_SIZE);

        HBox toast = new HBox(14, icon, text);
        toast.setAlignment(Pos.CENTER_LEFT);
        toast.setPadding(new Insets(2, 14, 2, 4));
        toast.setMaxWidth(Region.USE_PREF_SIZE);
        toast.setMinHeight(Region.USE_PREF_SIZE);
        toast.getStyleClass().add(error ? "gt-toast-error" : "gt-toast-info");
        return toast;
    }

    private static void leave(HBox toast) {
        Timeline out = move(toast, -30, 0, Interpolator.EASE_IN);
        out.setOnFinished(_ -> STACK.getChildren().remove(toast));
        out.play();
    }

    private static Timeline move(HBox toast, double y, double opacity, Interpolator how) {
        return new Timeline(new KeyFrame(SLIDE,
                new KeyValue(toast.translateYProperty(), y, how),
                new KeyValue(toast.opacityProperty(), opacity, how)));
    }
}
