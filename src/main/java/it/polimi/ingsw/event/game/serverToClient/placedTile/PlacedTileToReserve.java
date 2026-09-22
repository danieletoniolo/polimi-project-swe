package it.polimi.ingsw.event.game.serverToClient.placedTile;

import it.polimi.ingsw.event.type.Event;
import java.io.Serializable;

/**
 * This event is used when a player place a tile on the reserve.
 * @param nickname is the userID of the player who placed the tile.
 * @author Daniele Toniolo
 */
public record PlacedTileToReserve(
        String nickname
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;
}
