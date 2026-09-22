package it.polimi.ingsw.event.game.serverToClient.pickedTile;

import it.polimi.ingsw.event.type.Event;

import java.io.Serializable;

/**
 * This event is triggered when a player picks hidden tiles from the board.
 * It is used to notify the number of hidden tiles that remain on the board.
 * @author Vittorio Sironi
 */
public record NumberHiddenTiles(
        int hiddenTilesCount
) implements Event, Serializable {
    /** Client and server ship as separate jars: a computed id would differ between
     * two builds of the same type and fail deserialization at runtime. */
    private static final long serialVersionUID = 1L;

}
