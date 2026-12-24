package it.polimi.ingsw.view.gui.utils;

import it.polimi.ingsw.utils.Logger;
import it.polimi.ingsw.view.gui.effects.Starfield;
import javafx.animation.AnimationTimer;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.net.URL;

/**
 * Where a screen is.
 * <p>
 * Each used to be a flat picture behind everything. These have three layers that move by different
 * amounts when the pointer does — the far sky, the stars, and the interface that stays put — which
 * is all it takes for the eye to read a depth into them.
 */
public final class Backdrop {
    /** The box's own illustration, for the first thing anybody sees. */
    public static final String TITLE = "/image/background/background1.png";

    /** The yard: where games are found and ships are built. */
    public static final String DOCK = "/image/space/dock.jpg";

    /** Open space, for everything that happens after launch. */
    public static final String FLIGHT = "/image/space/flight.jpg";

    /** How much bigger than the window the picture is, which is how far it may lean. */
    private static final double SPARE = 0.035;

    private static final String VEIL =
            "-fx-background-color: radial-gradient(center 50% 45%, radius 80%, "
                    + "rgba(7, 9, 32, 0.35) 0%, rgba(7, 9, 32, 0.85) 100%);";

    private Backdrop() {
    }

    /**
     * Puts a place behind a screen.
     *
     * @param root  the screen's root
     * @param image one of the places above
     */
    public static void apply(StackPane root, String image) {
        URL url = Backdrop.class.getResource(image);
        if (url == null) {
            Logger.getInstance().logError("Missing background: " + image, true);
            return;
        }
        Region sky = filling(root, SPARE);
        sky.setStyle("-fx-background-image: url('" + url.toExternalForm() + "'); "
                + "-fx-background-size: cover; "
                + "-fx-background-position: center center;");
        root.getChildren().add(0, sky);

        int above = 1;
        if (TITLE.equals(image)) {
            // The illustration is as bright as the logo that goes on top of it.
            Region veil = filling(root, 0);
            veil.setStyle(VEIL);
            root.getChildren().add(above++, veil);
        }
        lean(root, sky, above, FLIGHT.equals(image) ? Starfield.Heading.UP : Starfield.Heading.ADRIFT);
    }

    /** A layer as large as the window whatever its size, and out of the way of the layout. */
    private static Region filling(StackPane root, double spare) {
        Region layer = new Region();
        layer.setManaged(false);
        layer.setMouseTransparent(true);
        Runnable fit = () -> layer.resizeRelocate(-root.getWidth() * spare, -root.getHeight() * spare,
                root.getWidth() * (1 + 2 * spare), root.getHeight() * (1 + 2 * spare));
        root.widthProperty().addListener((_, _, _) -> fit.run());
        root.heightProperty().addListener((_, _, _) -> fit.run());
        fit.run();
        return layer;
    }

    /** Leans the layers away from the pointer, catching up with it rather than following it. */
    private static void lean(StackPane root, Region sky, int above, Starfield.Heading heading) {
        double[] wanted = {0, 0};
        double[] now = {0, 0};
        root.addEventFilter(MouseEvent.MOUSE_MOVED, event -> {
            wanted[0] = event.getX() / Math.max(1, root.getWidth()) - 0.5;
            wanted[1] = event.getY() / Math.max(1, root.getHeight()) - 0.5;
        });
        Starfield[] stars = {null};
        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long time) {
                now[0] += (wanted[0] - now[0]) * 0.05;
                now[1] += (wanted[1] - now[1]) * 0.05;
                sky.setTranslateX(-now[0] * root.getWidth() * SPARE);
                sky.setTranslateY(-now[1] * root.getHeight() * SPARE);
                if (stars[0] != null) {
                    stars[0].lean(-now[0], -now[1]);
                }
            }
        };
        root.sceneProperty().addListener((_, _, scene) -> {
            if (scene == null) {
                timer.stop();
            } else {
                // Only now: until this screen is the one on show, the stars belong to the last one.
                stars[0] = Starfield.behind(root, above, heading);
                timer.start();
            }
        });
    }
}
