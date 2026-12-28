package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.gui.effects.Incoming;
import it.polimi.ingsw.view.gui.effects.Particles;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.cards.hit.HitCourse;
import it.polimi.ingsw.view.miniModel.cards.hit.HitDirectionView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitTypeView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitView;
import it.polimi.ingsw.view.miniModel.spaceship.SpaceShipView;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.util.Duration;
import org.javatuples.Pair;

/**
 * What there is to see of a hit on the player's own ship.
 * <p>
 * It comes in as soon as the dice have said where. If there is something the player can do about it, or
 * nothing at all, it waits in front of the ship until the server has said how it ended: the answer is
 * always the server's, and this only shows it. What does no harm does not wait for anybody.
 *
 * @author Daniele Toniolo
 */
public final class FlightHits {
    /** How long a meteor has, between coming in and being shot down by a cannon that needs nobody to fire it. */
    private static final double CAUGHT = 0.85;

    /** How much smaller the ship looks while something is coming: there is no room around it otherwise. */
    private static final double AWAY = 0.84;

    /** How long the smoke of a hit is looked at before going back to the ship, in seconds. */
    private static final double SMOKE = 0.6;

    private static Animation look;

    private static final MiniModel mm = MiniModel.getInstance();

    private FlightHits() {
    }

    /**
     * The next hit is on its way. Called where the events arrive, while the card and the dice are
     * still about this one.
     *
     * @param protection what the server says of it: below zero nothing can stop it, zero something can, above it does no harm
     */
    public static void comes(int protection) {
        Optional<HitView> hit = mm.getShuffledDeckView().getDeck().isEmpty() ? Optional.empty() : mm.getShuffledDeckView().getDeck().peek().getComing();
        Pair<Integer, Integer> dice = mm.getDice();
        if (hit.isEmpty() || dice == null) {
            return;
        }
        SpaceShipView model = mm.getClientPlayer().getShip();
        HitCourse course = HitCourse.of(model, hit.get(), dice.getValue0() + dice.getValue1() - 1);
        Platform.runLater(() -> show(model, course, protection));
    }

    private static void show(SpaceShipView model, HitCourse course, int protection) {
        Pair<Node, SpaceShipController> shown = ship();
        SpaceShipController ship = shown.getValue1();
        Incoming sky = ship.incoming();
        HitTypeView type = course.hit().getType();
        HitDirectionView side = course.hit().getDirection();
        Rectangle2D hull = ship.hull();
        Optional<Point2D> target = ship.place(course.target());
        look(shown.getValue0(), AWAY);
        sky.whenQuiet(() -> {
            PauseTransition wait = new PauseTransition(Duration.seconds(SMOKE));
            wait.setOnFinished(_ -> back(shown));
            wait.play();
        });
        if (target.isEmpty()) {
            sky.passes(type, side, hull, ship.lane(side, course.line()));
        } else if (protection <= 0) {
            // Large meteors are shot at, and nothing goes up between them and the ship.
            boolean shield = protection == 0 && type != HitTypeView.LARGEMETEOR;
            sky.waits(type, side, hull, target.get(), shield, ship.picture(course.target()), () -> !model.has(course.target()));
        } else if (course.gun() != null) {
            shootDown(ship, course);
        } else {
            sky.bounces(type, side, hull, target.get(), at -> over(layer -> {
                Sounds.play(Sound.BOUNCE, layer, at);
                layer.flash(layer.local(at), 34);
                layer.rubble(layer.local(at), 0.7, 6);
            }));
        }
    }

    /** A cannon that is always loaded does it by itself. */
    private static void shootDown(SpaceShipController ship, HitCourse course) {
        HitDirectionView side = course.hit().getDirection();
        List<Supplier<Point2D>> end = new ArrayList<>();
        end.add(ship.incoming().shotDown(course.hit().getType(), side, ship.hull(), ship.lane(side, course.line()), CAUGHT, () -> breaksUp(end.getFirst().get())));
        PauseTransition wait = new PauseTransition(Duration.seconds(CAUGHT - Particles.FLIGHT));
        wait.setOnFinished(_ -> over(layer -> {
            Point2D muzzle = ship.muzzle(course.gun());
            Point2D from = layer.local(muzzle);
            Sounds.play(Sound.CANNON, layer, muzzle);
            layer.flash(from, 30);
            layer.trail(from, layer.local(end.getFirst().get()));
        }));
        wait.play();
    }

    /** Where what is waiting to hit the ship is, in the scene, if something is. */
    static Optional<Point2D> where() {
        return ship().getValue1().incoming().where();
    }

    /** The cannons the player has fired at it have got there. */
    static void shotDown() {
        where().ifPresent(at -> {
            ship().getValue1().incoming().gone();
            breaksUp(at);
        });
    }

    /** The shield is up, and it runs into it. */
    static void stopped() {
        SpaceShipController ship = ship().getValue1();
        ship.incoming().stopped(ship.hull(), at -> over(layer -> {
            Sounds.play(Sound.SHIELD_HIT, layer, at);
            layer.flash(layer.local(at), 60);
            layer.rubble(layer.local(at), 0.8, 5);
        }));
    }

    /** The card is over, and whatever had not been decided with it. */
    static void forget() {
        Pair<Node, SpaceShipController> ship = ship();
        ship.getValue1().incoming().gone();
        back(ship);
    }

    /** Looks at the ship from further away, or from where it was. */
    private static void look(Node ship, double share) {
        if (look != null) {
            look.stop();
        }
        look = Animations.look(ship, share);
    }

    /** Back to the ship, unless there is something else coming. */
    private static void back(Pair<Node, SpaceShipController> ship) {
        if (ship.getValue0().getScaleX() != 1 && ship.getValue1().incoming().quiet()) {
            look(ship.getValue0(), 1);
        }
    }

    /**
     * Parts of the ship have been destroyed: by what was waiting to, if something was, and it gets there first.
     *
     * @param cells the row and the column of each
     */
    public static void destroyed(List<Pair<Integer, Integer>> cells) {
        SpaceShipController ship = ship().getValue1();
        if (cells.size() == 1 && ship.incoming().waiting()) {
            ship.incoming().strikes(ship.place(cells.getFirst().getValue0(), cells.getFirst().getValue1()), at -> {
                comesApart(cells);
                over(layer -> layer.flash(layer.local(at), 64));
            });
        } else {
            comesApart(cells);
        }
    }

    /** The ship takes the blow where it is felt, and comes apart where it was hit. */
    private static void comesApart(List<Pair<Integer, Integer>> cells) {
        Pair<Node, SpaceShipController> ship = ship();
        if (!cells.isEmpty()) {
            Bounds first = ship.getValue1().cellBounds(cells.getFirst().getValue0(), cells.getFirst().getValue1());
            Sounds.play(Sound.HIT, ship.getValue0(), new Point2D(first.getCenterX(), first.getCenterY()));
        }
        over(layer -> {
            for (Pair<Integer, Integer> cell : cells) {
                Bounds where = layer.local(ship.getValue1().cellBounds(cell.getValue0(), cell.getValue1()));
                layer.debris(new Point2D(where.getCenterX(), where.getCenterY()), where.getWidth() / 100);
            }
        });
        Animations.shake(ship.getValue0());
    }

    private static void breaksUp(Point2D scene) {
        Sounds.play(Sound.ROCK_BROKEN, ship().getValue0(), scene);
        over(layer -> {
            Point2D at = layer.local(scene);
            layer.debris(at, 0.9);
            layer.rubble(at, 1.1, 14);
        });
    }

    private static void over(Consumer<Particles> then) {
        Particles.over(ship().getValue0()).ifPresent(then);
    }

    private static Pair<Node, SpaceShipController> ship() {
        return Nodes.of(mm.getClientPlayer().getShip());
    }
}
