package it.polimi.ingsw.network.p2p;

/**
 * A code that cannot be used, and why: whoever pasted it needs to know what to ask for.
 */
public class BadCodeException extends Exception {
    /** What is wrong with it. */
    public enum Reason {
        /** Nothing was pasted. */
        EMPTY,
        /** Some other text: a message, an address, half a link. */
        NOT_A_CODE,
        /** One of ours, but a piece is missing or has changed on the way. */
        DAMAGED,
        /** An invitation where an answer goes, or the other way round. */
        WRONG_KIND,
        /** Made by a version of the game that writes them differently. */
        OTHER_VERSION,
        /** Made too long ago: the machine that made it is no longer waiting. */
        EXPIRED,
        /** An answer to an invitation this machine is not waiting on. */
        UNKNOWN_INVITE
    }

    private final Reason reason;

    public BadCodeException(Reason reason) {
        super("Unusable code: " + reason);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
