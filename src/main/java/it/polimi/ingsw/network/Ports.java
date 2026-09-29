package it.polimi.ingsw.network;

/**
 * The two ports the game speaks on.
 * <p>
 * They were written as literals in four places — twice in the client, twice in the server — which
 * is three places too many for a number a player has to open on a router.
 *
 * @author Daniele Toniolo
 */
public final class Ports {
    /** Where the socket transport listens. */
    public static final int TCP = 2550;

    /** Where the RMI registry lives. */
    public static final int RMI = 2551;

    private Ports() {
    }
}
