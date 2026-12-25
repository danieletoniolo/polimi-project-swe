package it.polimi.ingsw.network.p2p;

import it.polimi.ingsw.network.exceptions.ConnectionException;
import it.polimi.ingsw.network.p2p.BadCodeException.Reason;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * The players a host is waiting for: a code each, answered in whatever order they come.
 * <p>
 * One code cannot do for everybody. Each connection has its own password and its own hole in the
 * router, and a second player answering the same invitation would find it taken.
 */
public final class Invitations {
    private final Map<Integer, PeerLink> waiting = new HashMap<>();

    /**
     * A code for one more player.
     *
     * @throws ConnectionException if this machine cannot make one
     */
    public String next() {
        PeerLink link = PeerLink.invite();
        synchronized (waiting) {
            PeerLink before = waiting.put(link.number(), link);
            if (before != null) {
                before.close();
            }
        }
        return link.code();
    }

    /**
     * Lets in whoever sent this answer.
     *
     * @param reply    what they sent; it says by itself which invitation it answers
     * @param patience how long to try for
     * @throws BadCodeException    if it is no use. The invitations are still good
     * @throws ConnectionException if the two machines cannot reach each other. That invitation is spent
     */
    public P2PConnection accept(String reply, Duration patience) throws BadCodeException, InterruptedException {
        PeerCode guest = PeerCode.decode(reply, PeerCode.Kind.REPLY, Instant.now());
        PeerLink link;
        synchronized (waiting) {
            link = waiting.remove(guest.invite());
        }
        if (link == null) {
            throw new BadCodeException(Reason.UNKNOWN_INVITE);
        }
        link.answer(guest);
        return link.await(patience);
    }

    /** Stops waiting for whoever has not answered. */
    public void close() {
        synchronized (waiting) {
            waiting.values().forEach(PeerLink::close);
            waiting.clear();
        }
    }
}
