package it.polimi.ingsw.view.gui.controllers.misc;

import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/**
 * One face of a die. The roll used to go past as a sentence, five seconds long.
 */
public final class Die extends Pane {
    private static final double SIZE = 46;

    /** Which of the seven places a pip can be in each face uses: corners, sides, middle. */
    private static final String[] FACES = {"m", "ad", "amd", "abcd", "abcdm", "abcdlr"};

    public Die(int value) {
        setMinSize(SIZE, SIZE);
        setPrefSize(SIZE, SIZE);
        setMaxSize(SIZE, SIZE);
        getStyleClass().add("gt-die");
        for (char place : FACES[Math.clamp(value, 1, 6) - 1].toCharArray()) {
            double x = switch (place) {
                case 'a', 'c', 'l' -> 0.26;
                case 'b', 'd', 'r' -> 0.74;
                default -> 0.5;
            };
            double y = switch (place) {
                case 'a', 'b' -> 0.26;
                case 'c', 'd' -> 0.74;
                default -> 0.5;
            };
            getChildren().add(new Circle(x * SIZE, y * SIZE, SIZE * 0.095, Color.web("#1B1230")));
        }
        setEffect(new DropShadow(8, 0, 3, Color.color(0, 0, 0, 0.7)));
    }
}
