package it.polimi.ingsw.view.gui.screens;

import it.polimi.ingsw.view.gui.Nodes;
import it.polimi.ingsw.view.gui.sound.Sound;
import it.polimi.ingsw.view.gui.sound.Sounds;
import it.polimi.ingsw.view.gui.utils.Highlight;
import it.polimi.ingsw.view.miniModel.MiniModel;
import it.polimi.ingsw.view.miniModel.components.ComponentView;
import javafx.scene.Node;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * Parts of the player's ship being picked for something: double cannons to fire, double engines
 * to light, batteries to spend, crew to give up.
 * <p>
 * There was a copy of this for each kind — a list of IDs, a method to light the parts, two more
 * to reset their look and their clicks — and the copies had drifted. Cancelling the cannons left
 * them disabled; cancelling the engines left them faded; a battery could be picked more times
 * than it had charges, a cabin more times than it had crew; and lighting another kind of part
 * re-enabled a cannon already picked, so it could be picked twice.
 * <p>
 * Here a part can be picked as many times as it holds — once for a gun, once per charge or per
 * crew member — and every pick is marked on it. Cancelling forgets the picks and leaves the parts
 * offered, ready to be picked again.
 *
 * @author Daniele Toniolo
 */
final class ShipSelection {
    private final Predicate<ComponentView> eligible;
    private final Color light;
    private final ToIntFunction<ComponentView> capacity;
    private final Consumer<ComponentView> mark;
    private final Consumer<ComponentView> unmark;

    private final List<Integer> ids = new ArrayList<>();
    private final List<ComponentView> order = new ArrayList<>();
    private final Map<ComponentView, Integer> picks = new IdentityHashMap<>();
    private Runnable onChange = () -> { };
    private Sound sound = Sound.BUTTON;
    private boolean offered;

    /**
     * @param eligible which parts of the ship can be picked
     * @param light the colour they glow while they can be
     * @param capacity how many times one part can be picked
     * @param mark how a pick shows on a part, applied once per pick
     * @param unmark how a part goes back to looking unpicked
     */
    ShipSelection(Predicate<ComponentView> eligible, Color light, ToIntFunction<ComponentView> capacity,
                  Consumer<ComponentView> mark, Consumer<ComponentView> unmark) {
        this.eligible = eligible;
        this.light = light;
        this.capacity = capacity;
        this.mark = mark;
        this.unmark = unmark;
    }

    /** A gun or an engine: picked once. The picks show as what they are: switched on. */
    static ShipSelection once(Predicate<ComponentView> eligible, Color light) {
        return new ShipSelection(eligible, light, _ -> 1, _ -> { }, _ -> { });
    }

    /** What to do whenever something is picked or let off. */
    ShipSelection onChange(Runnable onChange) {
        this.onChange = onChange;
        return this;
    }

    /** What picking one of them sounds like, if not like pressing a button. */
    ShipSelection sounds(Sound sound) {
        this.sound = sound;
        return this;
    }

    /** The IDs picked, one entry per pick, in the order they were picked. */
    List<Integer> ids() {
        return Collections.unmodifiableList(ids);
    }

    /** The parts picked, in the order they were picked. */
    List<ComponentView> picked() {
        return Collections.unmodifiableList(order);
    }

    /** Lights the parts that can still be picked and lets them be clicked. */
    void offer() {
        offered = true;
        for (ComponentView part : parts()) {
            Node node = Nodes.of(part).getValue0();
            boolean spent = picks.getOrDefault(part, 0) >= capacity.applyAsInt(part);
            node.setEffect(spent ? null : Highlight.glow(light));
            node.setDisable(false);
            node.setOnMouseClicked(spent ? null : _ -> pick(part));
        }
    }

    /** Stops offering the parts, but keeps what has been picked and how it shows. */
    void withdraw() {
        offered = false;
        for (ComponentView part : parts()) {
            Node node = Nodes.of(part).getValue0();
            node.setEffect(null);
            node.setOnMouseClicked(null);
            node.setDisable(false);
        }
    }

    /** Forgets the picks; the parts stay offered if they were. */
    void cancel() {
        for (ComponentView part : picks.keySet()) {
            unmark.accept(part);
        }
        picks.clear();
        order.clear();
        ids.clear();
        if (offered) {
            offer();
        }
        onChange.run();
    }

    /** Forgets the picks and puts every part back as it was: no light, no click, no mark. */
    void clear() {
        cancel();
        withdraw();
    }

    private void pick(ComponentView part) {
        int already = picks.getOrDefault(part, 0);
        if (already >= capacity.applyAsInt(part)) {
            return;
        }
        picks.put(part, already + 1);
        if (already == 0) {
            order.add(part);
        }
        ids.add(part.getID());
        mark.accept(part);
        Sounds.play(sound);
        if (already + 1 >= capacity.applyAsInt(part)) {
            // Nothing left in it to pick: it stops answering clicks, so it no longer looks like it would.
            Node node = Nodes.of(part).getValue0();
            node.setOnMouseClicked(null);
            node.setEffect(null);
        }
        onChange.run();
    }

    private List<ComponentView> parts() {
        return parts(eligible);
    }

    /** The parts of the player's ship that are of a kind. */
    static List<ComponentView> parts(Predicate<ComponentView> eligible) {
        List<ComponentView> parts = new ArrayList<>();
        for (ComponentView[] row : MiniModel.getInstance().getClientPlayer().getShip().getSpaceShip()) {
            for (ComponentView part : row) {
                if (part != null && eligible.test(part)) {
                    parts.add(part);
                }
            }
        }
        return parts;
    }
}
