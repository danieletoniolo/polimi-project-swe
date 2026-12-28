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
    /** How an invitation starts, and how the answer to one does. */
    public static final String INVITE_MARK = PeerCode.Kind.INVITE.mark, REPLY_MARK = PeerCode.Kind.REPLY.mark;

    private record Waiting(PeerLink link, Instant since) {
    }

    private final Map<Integer, Waiting> waiting = new HashMap<>();

    /**
     * A code for one more player.
     *
     * @throws ConnectionException if this machine cannot make one
     */
    public String next() {
        PeerLink link = PeerLink.invite();
        synchronized (waiting) {
            // Nobody can answer these any more, and each holds a socket open.
            waiting.values().removeIf(old -> {
                boolean over = old.since().plus(PeerCode.LASTS).isBefore(Instant.now());
                if (over) {
                    old.link().close();
                }
                return over;
            });
            Waiting before = waiting.put(link.number(), new Waiting(link, Instant.now()));
            if (before != null) {
                before.link().close();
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
        Waiting invitation;
        synchronized (waiting) {
            invitation = waiting.remove(guest.invite());
        }
        if (invitation == null) {
            throw new BadCodeException(Reason.UNKNOWN_INVITE);
        }
        invitation.link().answer(guest);
        return invitation.link().await(patience);
    }

    /**
     * Whether a code says how to find its machine from another network, or only from its own.
     *
     * @param code an invitation or an answer
     */
    public static boolean reachesInternet(String code) {
        try {
            PeerCode.Kind kind = code.startsWith(INVITE_MARK) ? PeerCode.Kind.INVITE : PeerCode.Kind.REPLY;
            return PeerCode.decode(code, kind, Instant.now()).reachesInternet();
        } catch (BadCodeException e) {
            return false;
        }
    }

    /** Stops waiting for whoever has not answered. */
    public void close() {
        synchronized (waiting) {
            waiting.values().forEach(invitation -> invitation.link().close());
            waiting.clear();
        }
    }
}
