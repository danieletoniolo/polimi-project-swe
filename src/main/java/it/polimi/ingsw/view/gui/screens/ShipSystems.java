package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.controllers.ship.SpaceShipController;
import it.polimi.ingsw.view.gui.effects.Particles;
import it.polimi.ingsw.view.gui.effects.ShipPower;
import it.polimi.ingsw.view.gui.effects.Starfield;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.utils.Animations;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.cards.CardView;
import it.polimi.ingsw.view.miniModel.cards.hit.HitTypeView;
import it.polimi.ingsw.view.miniModel.components.CannonView;
import it.polimi.ingsw.view.miniModel.components.ComponentTypeView;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import it.polimi.ingsw.view.miniModel.player.PlayerDataView;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.util.Duration;
import org.javatuples.Pair;

/**
 * Which of the player's modules are running, how much they add up to, and the moment they are used.
 * <p>
 * What is on is never remembered: it follows from what the card asks for and what has been picked so
 * far, so it cannot be left on by a card that has gone. A single engine or cannon comes on by
 * itself, because it counts without being asked; a double one when it is picked, and only properly
 * once there is a battery for it.
 */
final class ShipSystems {
    /** What a double engine adds, and a double cannon that points ahead. */
    private static final int DOUBLE = 2;

    /** The tile the server named with the last hit: the one it lands on, or the cannon that can stop it. */
    private static Integer named;

    /** Runs for as long as there are shots of ours in the air. */
    private static PauseTransition salvo;

    private final CardsGameController screen;
    private final MiniModel mm = MiniModel.getInstance();

    ShipSystems(CardsGameController screen) {
        this.screen = screen;
    }

    static void hitNames(Integer tile) {
        named = tile;
    }

    /** Does that once the last shot in the air has landed, or straight away if there is none. */
    static void whenShotsLand(Runnable then) {
        if (salvo != null && salvo.getStatus() == Animation.Status.RUNNING) {
            salvo.setOnFinished(_ -> then.run());
        } else {
            then.run();
        }
    }

    /** Switches on what the moment calls for, and off the rest. */
    ShipPower update(ActionState state) {
        return ship().getValue1().power(switch (state) {
            case SELECT_ENGINES -> running(ComponentTypeView.SINGLE_ENGINE, screen.engines.picked());
            case SELECT_CANNONS -> running(ComponentTypeView.SINGLE_CANNON, screen.cannons.picked());
            case SELECT_SHIELD -> defence();
            default -> Map.of();
        });
    }

    /** How many steps the engines are worth with what is running now. */
    int thrust() {
        return me().getEnginesStrength() + DOUBLE * powered(screen.engines.picked()).size();
    }

    /** What the cannons are worth with what is running now. */
    float firepower() {
        float power = me().getCannonsStrength();
        for (ComponentView cannon : powered(screen.cannons.picked())) {
            // A cannon that does not point ahead is worth half.
            power += cannon.getClockWise() == 0 ? DOUBLE : DOUBLE / 2f;
        }
        return power;
    }

    /** The server has said yes: everything that is running does what it is there for. */
    void release(ActionState state) {
        Node ship = ship().getValue0();
        List<ShipPower.Muzzle> muzzles = update(state).release();
        switch (state) {
            case SELECT_ENGINES -> {
                Sounds.play(Sound.ENGINES);
                Animations.surge(ship);
                Starfield.rush();
            }
            case SELECT_CANNONS -> {
                Node enemy = Nodes.of(mm.getShuffledDeckView().getDeck().peek()).getValue0();
                shoot(muzzles, (layer, _) -> layer.centreOf(enemy));
            }
            case SELECT_SHIELD -> {
                if (!muzzles.isEmpty()) {
                    Optional<Point2D> meteor = FlightHits.where();
                    shoot(muzzles, (layer, muzzle) -> layer.local(meteor.orElse(muzzle.beyond())));
                    whenShotsLand(FlightHits::shotDown);
                } else if (!screen.batteries.ids().isEmpty()) {
                    Sounds.play(Sound.SHIELD);
                    FlightHits.stopped();
                }
            }
            default -> {
            }
        }
    }

    /**
     * One bolt from every barrel, one after the other.
     *
     * @param target what is being shot at, or nothing to shoot straight ahead
     */
    private void shoot(List<ShipPower.Muzzle> muzzles, BiFunction<Particles, ShipPower.Muzzle, Point2D> target) {
        if (muzzles.isEmpty()) {
            return;
        }
        salvo = new PauseTransition(Duration.seconds(muzzles.getLast().after() + Particles.FLIGHT));
        salvo.play();
        Particles.over(ship().getValue0()).ifPresent(layer -> {
            for (ShipPower.Muzzle muzzle : muzzles) {
                Point2D from = layer.local(muzzle.at());
                Point2D at = target.apply(layer, muzzle);
                PauseTransition wait = new PauseTransition(Duration.seconds(muzzle.after()));
                wait.setOnFinished(_ -> {
                    Sounds.play(Sound.CANNON, layer, muzzle.at());
                    layer.trail(from, at);
                });
                wait.play();
            }
        });
    }

    private Map<ComponentView, Double> running(ComponentTypeView always, List<ComponentView> picked) {
        Map<ComponentView, Double> on = new IdentityHashMap<>();
        for (ComponentView part : parts()) {
            if (part.getType() == always) {
                on.put(part, ShipPower.READY);
            }
        }
        picked.forEach(part -> on.put(part, ShipPower.PILOT));
        powered(picked).forEach(part -> on.put(part, ShipPower.READY));
        return on;
    }

    /** One battery each, in the order they were picked. */
    private List<ComponentView> powered(List<ComponentView> picked) {
        return picked.subList(0, Math.min(picked.size(), screen.batteries.ids().size()));
    }

    /** A large meteor is shot down by the cannon that lines up with it; anything else meets the shields. */
    private Map<ComponentView, Double> defence() {
        Map<ComponentView, Double> on = new IdentityHashMap<>();
        double level = screen.batteries.ids().isEmpty() ? ShipPower.PILOT : ShipPower.READY;
        CardView card = mm.getShuffledDeckView().getDeck().peek();
        boolean large = card.getComing().filter(hit -> hit.getType() == HitTypeView.LARGEMETEOR).isPresent();
        for (ComponentView part : parts()) {
            boolean stops = large ? part instanceof CannonView && named != null && part.getID() == named
                    : part.getType() == ComponentTypeView.SHIELD;
            if (stops) {
                on.put(part, level);
            }
        }
        return on;
    }

    private List<ComponentView> parts() {
        return ShipSelection.parts(_ -> true);
    }

    private PlayerDataView me() {
        return mm.getClientPlayer();
    }

    private Pair<Node, SpaceShipController> ship() {
        return Nodes.of(me().getShip());
    }
}
