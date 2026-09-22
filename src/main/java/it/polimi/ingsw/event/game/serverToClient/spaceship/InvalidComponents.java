package it.polimi.ingsw.event.game.serverToClient.spaceship;

import it.polimi.ingsw.event.type.Event;
import org.javatuples.Pair;

import java.io.Serializable;
import java.util.List;

/**
 * This event is used to notify the client about the invalid components of a spaceship.
 * It contains the nickname of the player and a list of pairs representing the invalid components.
 * Each pair consists of two integers: row and column indices of the invalid component in the spaceship grid.
 * If the ship has no invalid components, the list will be empty.
 *
 * @param nickname            The nickname of the player whose spaceship has invalid components.
 * @param invalidComponents   A list of pairs representing the invalid components.
 * @author Vittorio Sironi
 */
public record InvalidComponents(
        String nickname,
        List<Pair<Integer, Integer>> invalidComponents
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
