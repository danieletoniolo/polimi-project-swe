import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.gui.effects.Particles;
import it.polimi.ingsw.view.gui.effects.Starfield;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.components.CannonView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import org.javatuples.Pair;

/**
 * The game's effects, started on a screen and stopped a fraction of a second in, to be photographed.
 *
 * Each one does what the game does when the event arrives, then steps the particles on by hand:
 * an effect that has finished, or not yet begun, shows nothing.
 */
final class Effects {
    private Effects() {
    }

    /**
     * The sky behind the menus five seconds in, the same in every shot. {@code -Dstars.at=25}
     * photographs it later, to see that it moves.
     */
    static void starfield(StackPane screen) {
        double at = Double.parseDouble(System.getProperty("stars.at", "5"));
        for (Node child : screen.getChildren()) {
            if (child instanceof Starfield field) {
                field.drawAt(at);
            }
        }
    }

    /** Three tiles of the player's ship blown off, a sixth of a second ago. */
    static void debris(StackPane screen) {
        Pair<Node, SpaceShipController> ship = Nodes.of(MiniModel.getInstance().getClientPlayer().getShip());
        Particles layer = Particles.on(screen);
        for (int[] cell : new int[][]{{6, 5}, {7, 7}, {8, 4}}) {
            Bounds where = layer.local(ship.getValue1().cellBounds(cell[0], cell[1]));
            layer.debris(new Point2D(where.getCenterX(), where.getCenterY()), where.getWidth() / 100);
        }
        layer.advance(0.16);
    }

    /** Every gun on the ship firing at the card, caught in flight. */
    static void cannons(StackPane screen) {
        Node target = Nodes.of(MiniModel.getInstance().getShuffledDeckView().getDeck().peek()).getValue0();
        Particles layer = Particles.on(screen);
        Point2D at = layer.centreOf(target);
        for (ComponentView[] row : MiniModel.getInstance().getClientPlayer().getShip().getSpaceShip()) {
            for (ComponentView component : row) {
                if (component instanceof CannonView && Nodes.of(component).getValue0().getScene() != null) {
                    layer.trail(layer.centreOf(Nodes.of(component).getValue0()), at, Color.web("#FF6BF0"));
                }
            }
        }
        layer.advance(0.2);
    }

    /** The card just turned face up, at the height of its glow. */
    static void reveal(StackPane screen) {
        Node card = Nodes.of(MiniModel.getInstance().getShuffledDeckView().getDeck().peek()).getValue0();
        DropShadow glow = new DropShadow(38, Color.web("#FECD0A"));
        glow.setSpread(0.4);
        card.setEffect(glow);
        Particles layer = Particles.on(screen);
        layer.sparkle(layer.local(card.localToScene(card.getBoundsInLocal())), Color.web("#FFD54A"));
        layer.advance(0.25);
    }
}
