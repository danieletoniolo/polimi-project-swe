package it.polimi.ingsw.client;

import it.polimi.ingsw.Client;
import it.polimi.ingsw.event.NetworkTransceiver;
import it.polimi.ingsw.network.exceptions.BadHostException;
import it.polimi.ingsw.network.exceptions.BadPortException;
import it.polimi.ingsw.network.exceptions.ConnectionException;
import it.polimi.ingsw.network.exceptions.SocketCreationException;
import it.polimi.ingsw.utils.I18n;
import it.polimi.ingsw.network.Connection;
import it.polimi.ingsw.network.Ports;
import it.polimi.ingsw.network.rmi.RMIConnection;
import it.polimi.ingsw.network.tcp.TCPConnection;
import it.polimi.ingsw.server.GameServer;
import it.polimi.ingsw.view.EventHandlerClient;
import it.polimi.ingsw.view.Manager;
import it.polimi.ingsw.view.miniModel.MiniModel;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.prefs.Preferences;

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

    /** Long enough for a server across a slow link, short enough not to look like a hang. */
    private static final Duration HANDSHAKE = Duration.ofSeconds(10);

    /** This machine, from the inside: the one address that no network can take away. */
    private static final String HERE = "127.0.0.1";

    private static final Preferences PREFS = Preferences.userNodeForPackage(ClientBoot.class);
    private static final String ADDRESS_KEY = "connect.address";
    private static final String TRANSPORT_KEY = "connect.transport";

    /** Whether the game being played is the one this program is hosting. */
    private static volatile boolean atHome;

    /** What hears from the server, new for each server. */
    private static Supplier<Manager> listening;

    private ClientBoot() {
    }

    /**
     * Gets ready to talk to a server. Before anything else here.
     *
     * @param ui makes what hears from the server: it is asked again every time the player starts over
     */
    public static void open(Supplier<Manager> ui) {
        listening = ui;
        startOver();
    }

    /**
     * Leaves the server and forgets everything about it, as if the program had just been opened.
     * Everything that belonged to that connection goes with it, rather than being put back in order
     * a piece at a time: a listener left over would hear each thing twice.
     */
    public static synchronized void startOver() {
        if (Client.transceiver != null) {
            Client.transceiver.hangUp();
        }
        atHome = false;
        MiniModel.getInstance().forget();
        Client.transceiver = new NetworkTransceiver();
        new EventHandlerClient(Client.transceiver, listening.get());
    }

    /** The address that last worked, in either interface: the best guess for this time. */
    public static String lastAddress() {
        return PREFS.get(ADDRESS_KEY, "127.0.0.1");
    }

    /** The transport that last worked, in either interface. */
    public static Transport lastTransport() {
        return Transport.RMI.name().equals(PREFS.get(TRANSPORT_KEY, null)) ? Transport.RMI : Transport.TCP;
    }

    /** Remembers an address and a transport that worked. */
    public static void remember(String address, Transport transport) {
        PREFS.put(ADDRESS_KEY, address);
        PREFS.put(TRANSPORT_KEY, transport.name());
    }

    /**
     * Connects and waits for the server to answer, and says in words what went wrong if anything
     * did. Blocks: never on a thread that draws.
     *
     * @return {@code null} once connected, or the reason, ready to show
     */
    public static String dial(Transport transport, String address) {
        try {
            connect(transport, address);
            if (awaitUserId(HANDSHAKE)) {
                return null;
            }
            // One that answers late would be there for the next attempt too, next to the good one.
            startOver();
            return I18n.get("connect.noHandshake");
        } catch (BadHostException e) {
            return I18n.get("connect.badHost", address);
        } catch (SocketCreationException e) {
            return I18n.get("connect.refused", address);
        } catch (BadPortException | IllegalStateException e) {
            return I18n.get("connect.rmiFailed");
        } catch (Exception e) {
            return I18n.get("connect.failed", String.valueOf(e.getMessage()));
        }
    }

    /**
     * Goes and plays on the server this program is running, without going through the network: it
     * used to dial the address given to the others, and when the network that address belonged to
     * went away, whoever was hosting was thrown out of their own game.
     *
     * @return {@code null} once connected, or the reason, ready to show
     */
    public static String dialHome() {
        String failure = dial(Transport.TCP, HERE);
        atHome = failure == null;
        return failure;
    }

    /** Whether the game being played is the one this program is hosting. */
    public static boolean isAtHome() {
        return atHome;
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
     * Starts a server inside this program, for others to join at that address. Blocks while the
     * ports are opened: never on a thread that draws. If there is one already it is as good, since
     * it cannot be stopped.
     *
     * @param advertised the address the other players will type
     * @return {@code null} once it is up, or the reason it is not, ready to show
     */
    public static String host(String advertised) {
        if (hostedAt().isPresent()) {
            return null;
        }
        try {
            GameServer.start(advertised);
            return null;
        } catch (ConnectionException e) {
            return I18n.get("host.portInUse", String.valueOf(e.getMessage()));
        } catch (Exception e) {
            return I18n.get("host.failed", String.valueOf(e.getMessage()));
        }
    }

    /** The address this program is hosting a game at, if it is hosting one. */
    public static Optional<String> hostedAt() {
        return GameServer.running().map(GameServer::advertisedAddress);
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
