package it.polimi.ingsw.event.game.serverToClient.pickedTile;

import it.polimi.ingsw.event.type.Event;
import java.io.Serializable;

/**
 * This event is used when a player pick a tile from the spaceship.
 * @param nickname          is the userID of the player that pick the tile.
 * @param clockwiseRotation The rotation of the tile in a clockwise direction, represented as an integer.
 * @author Vittorio Sironi
 */
public record PickedTileFromSpaceship(
        String nickname,
        int clockwiseRotation
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;
}
