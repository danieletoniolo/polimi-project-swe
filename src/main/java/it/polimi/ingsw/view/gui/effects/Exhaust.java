package it.polimi.ingsw.view.gui.effects;

import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.components.EngineView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

import java.util.ArrayList;
import java.util.List;

/**
 * Fire from the engines of a ship in flight.
 * <p>
 * Drawn from the ship itself, so losing an engine puts its flame out. Behind the tiles, since the
 * fire comes from inside the nozzle. Like the starfield, each flame is a function of time and can
 * be drawn at any moment on its own.
 */
public final class Exhaust extends Canvas {
    /** Where the nozzles of an engine end, as a share of its tile. */
    private static final double[] SINGLE = {0.50};
    private static final double[] DOUBLE = {0.31, 0.69};
    private static final double MOUTH = 0.93;

    private record Nozzle(int row, int col, double at, double width) {
    }

    private final List<Nozzle> nozzles = new ArrayList<>();
    private double cell;
    private double left;
    private double top;

    public Exhaust() {
        setMouseTransparent(true);
        setManaged(false);
        long born = System.nanoTime();
        AnimationTimer timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                drawAt((now - born) / 1e9);
            }
        };
        sceneProperty().addListener((_, _, scene) -> {
            if (scene == null) {
                timer.stop();
            } else {
                timer.start();
            }
        });
    }

    /**
     * Says which engines are lit.
     *
     * @param ship      the ship
     * @param rowOffset the model's row that is drawn first
     * @param colOffset the model's column that is drawn first
     */
    public void light(SpaceShipView ship, int rowOffset, int colOffset) {
        nozzles.clear();
        ComponentView[][] parts = ship.getSpaceShip();
        for (int row = 0; row < parts.length; row++) {
            for (int col = 0; col < parts[row].length; col++) {
                if (!(parts[row][col] instanceof EngineView engine) || engine.getClockWise() % 4 != 0) {
                    continue;
                }
                boolean twin = engine.getType() == ComponentTypeView.DOUBLE_ENGINE;
                for (double at : twin ? DOUBLE : SINGLE) {
                    // The model keeps only the part of the grid a ship can use, and already starts there.
                    nozzles.add(new Nozzle(row + SpaceShipView.ROW_OFFSET - rowOffset, col + SpaceShipView.COL_OFFSET - colOffset, at, twin ? 0.24 : 0.30));
                }
            }
        }
    }

    /**
     * Follows the ship as the window resizes.
     *
     * @param left where the hull starts across
     * @param top  where it starts down
     * @param cell how wide a tile is
     */
    public void place(double left, double top, double cell) {
        this.left = left;
        this.top = top;
        this.cell = cell;
    }

    /** The flames as they are that many seconds in. */
    public void drawAt(double seconds) {
        GraphicsContext g = getGraphicsContext2D();
        g.clearRect(0, 0, getWidth(), getHeight());
        for (int i = 0; i < nozzles.size(); i++) {
            Nozzle nozzle = nozzles.get(i);
            double x = left + (nozzle.col + nozzle.at) * cell;
            double y = top + (nozzle.row + MOUTH) * cell;
            // Three slow waves that never line up again: a flicker without a rhythm.
            double beat = 0.82 + 0.10 * Math.sin(seconds * 23 + i * 1.7) + 0.06 * Math.sin(seconds * 41 + i * 2.9) + 0.05 * Math.sin(seconds * 7.3 + i);
            double sway = Math.sin(seconds * 5.1 + i * 2.3) * 0.02 * cell;
            double width = nozzle.width * cell;
            double length = 0.80 * cell * beat;

            g.setFill(new RadialGradient(0, 0, x, y + length * 0.25, cell * 0.52, false, CycleMethod.NO_CYCLE,
                    new Stop(0, Color.rgb(255, 150, 50, 0.42 * beat)), new Stop(1, Color.TRANSPARENT)));
            g.fillOval(x - cell * 0.52, y + length * 0.25 - cell * 0.52, cell * 1.04, cell * 1.04);

            tongue(g, x, y, width, length, sway, Color.rgb(255, 176, 40, 0.85), Color.rgb(255, 60, 20, 0));
            tongue(g, x, y, width * 0.66, length * 0.70, sway * 0.7, Color.rgb(255, 238, 150, 0.95), Color.rgb(255, 150, 30, 0));
            tongue(g, x, y, width * 0.36, length * 0.42, sway * 0.4, Color.rgb(255, 255, 255, 1), Color.rgb(170, 220, 255, 0));
        }
    }

    private static void tongue(GraphicsContext g, double x, double y, double width, double length, double sway, Color hot, Color cold) {
        g.setFill(new LinearGradient(0, y, 0, y + length, false, CycleMethod.NO_CYCLE, new Stop(0, hot), new Stop(0.35, hot.deriveColor(0, 1, 1, 0.8)), new Stop(1, cold)));
        g.beginPath();
        g.moveTo(x - width / 2, y);
        g.bezierCurveTo(x - width * 0.72, y + length * 0.38, x - width * 0.18 + sway, y + length * 0.72, x + sway, y + length);
        g.bezierCurveTo(x + width * 0.18 + sway, y + length * 0.72, x + width * 0.72, y + length * 0.38, x + width / 2, y);
        g.closePath();
        g.fill();
    }
}
