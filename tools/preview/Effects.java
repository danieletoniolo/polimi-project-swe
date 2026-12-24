import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.view.gui.GuiManager;
import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.gui.effects.Particles;
import it.polimi.ingsw.view.gui.effects.ShipPower;
import it.polimi.ingsw.view.gui.effects.Starfield;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.effect.DropShadow;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import org.javatuples.Pair;

import java.lang.reflect.Field;
import java.util.function.Consumer;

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

    /**
     * Something of the ship's switched on, and as it looks that long after being let go.
     *
     * @param type    what to pick, if the card asks for a kind of module
     * @param charges how many batteries go with it
     * @param after   how long after it was let go; before it is, if less than nothing
     */
    static Consumer<StackPane> power(String choose, ComponentTypeView type, int charges, double after) {
        return screen -> {
            messagesElsewhere();
            if (choose != null) {
                press(screen, choose);
                pick(type, Integer.MAX_VALUE);
            }
            press(screen, "cards.selectBatteries");
            pick(ComponentTypeView.BATTERY, charges);
            SpaceShipController ship = Nodes.of(MiniModel.getInstance().getClientPlayer().getShip()).getValue1();
            ShipPower power = ship.currentPower();
            step(power, 1.2);
            if (after < 0) {
                return;
            }
            Particles layer = Particles.on(screen);
            Point2D card = layer.centreOf(Nodes.of(MiniModel.getInstance().getShuffledDeckView().getDeck().peek()).getValue0());
            power.muzzles().forEach(muzzle -> layer.trail(layer.local(muzzle.at()), card, Color.web("#FF6BF0")));
            power.release();
            step(power, after);
            layer.advance(Math.min(after, 0.2));
        };
    }

    /** What the game says while modules are picked would be written over the picture. */
    private static void messagesElsewhere() {
        try {
            Field window = GuiManager.class.getDeclaredField("scene");
            window.setAccessible(true);
            window.set(null, new Scene(new StackPane()));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void step(ShipPower power, double seconds) {
        for (double done = 0; done < seconds; done += 0.02) {
            power.advance(0.02);
        }
    }

    private static void press(StackPane screen, String key) {
        screen.lookupAll(".button").stream()
                .filter(node -> node instanceof Button button && I18n.get(key).equals(button.getText()))
                .findFirst().ifPresent(Effects::click);
    }

    private static void pick(ComponentTypeView type, int most) {
        for (ComponentView[] row : MiniModel.getInstance().getClientPlayer().getShip().getSpaceShip()) {
            for (ComponentView part : row) {
                if (part != null && part.getType() == type && most > 0 && Nodes.of(part).getValue0().getOnMouseClicked() != null) {
                    click(Nodes.of(part).getValue0());
                    most--;
                }
            }
        }
    }

    private static void click(Node node) {
        node.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 1, 1, 1, 1, MouseButton.PRIMARY, 1,
                false, false, false, false, true, false, false, true, false, true, null));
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
