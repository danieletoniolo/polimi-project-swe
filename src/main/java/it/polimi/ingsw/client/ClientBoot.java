package it.polimi.ingsw.client;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.network.Connection;
import it.polimi.ingsw.network.Ports;
import it.polimi.ingsw.network.rmi.RMIConnection;
import it.polimi.ingsw.network.tcp.TCPConnection;
import it.polimi.ingsw.view.miniModel.MiniModel;

import java.time.Duration;
import java.util.UUID;

/**
 * Dialling a server, for whichever interface asked.
 * <p>
 * This used to be the tail of {@code Client.main}, which meant only something that ran before the
 * window opened could use it. Both interfaces now reach a server from inside themselves, so the
 * two steps — connect, then wait for the server to say who you are — live here.
 *
 * @author Daniele Toniolo
 */
public final class ClientBoot {
    /** How a client reaches the server. */
    public enum Transport {
        /** A plain socket. The one that works through anything. */
        TCP,
        /** Remote method invocation, which needs the server reachable at the address it claims. */
        RMI
    }

    private ClientBoot() {
    }

    /**
     * Opens a connection to a server. Whatever the transport throws comes straight back out, with
     * its own type, so the caller can say which kind of failure it was.
     *
     * @param transport socket or RMI
     * @param address   where the server is
     */
    public static void connect(Transport transport, String address) {
        Connection connection = transport == Transport.RMI
                ? new RMIConnection(address, Ports.RMI)
                : new TCPConnection(address, Ports.TCP);
        Client.transceiver.connect(UUID.randomUUID(), connection);
    }

    /**
     * Waits for the server to hand back a user id, which is what says the handshake went through.
     * <p>
     * The wait used to have no deadline. On a terminal that only meant a stuck prompt; on a window
     * it would be a screen spinning forever with no way back, so a reachable-but-silent peer has
     * to come back as a failure rather than as nothing at all.
     *
     * @param timeout how long to give it
     * @return true when the handshake completed
     */
    public static boolean awaitUserId(Duration timeout) {
        MiniModel mm = MiniModel.getInstance();
        long deadline = System.nanoTime() + timeout.toNanos();
        synchronized (mm) {
            while (mm.getUserID() == null) {
                long left = deadline - System.nanoTime();
                if (left <= 0) {
                    return false;
                }
                try {
                    mm.wait(left / 1_000_000L + 1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }
        return true;
    }
}
