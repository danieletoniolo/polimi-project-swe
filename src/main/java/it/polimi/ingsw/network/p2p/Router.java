package it.polimi.ingsw.network.p2p;

import java.io.IOException;
import java.net.InetAddress;
import java.time.Duration;

/**
 * A router that opens a port when a program on its network asks it to.
 * <p>
 * Only the router can: it is what stands between the two networks. Many home ones take the request
 * from inside the house, in one of two languages, and it saves the player a trip to their settings.
 */
interface Router {
    /**
     * What it has opened.
     *
     * @param port  the port on its side, which may not be the one it was asked for
     * @param lasts how long before it closes it by itself. Zero if it never does
     */
    record Opened(int port, Duration lasts) {
    }

    /** Somebody else has that port. Another may be free. */
    final class PortTaken extends IOException {
        /** Exceptions are serializable, whether or not anybody sends this one. */
        private static final long serialVersionUID = 1L;

        PortTaken(String message) {
            super(message);
        }
    }

    /** Its address on the internet. */
    InetAddress outside();

    /** The address this machine has on its network. */
    InetAddress self();

    /**
     * Has what arrives at a port of its own sent to one of this machine's. Asking for the same again
     * starts the time over.
     *
     * @param inside  the port here
     * @param outside the port there, if it is free
     * @param time    how long for
     */
    Opened open(int inside, int outside, Duration time) throws IOException;

    /** Closes a port it has opened. */
    void close(int inside, int outside) throws IOException;
}
