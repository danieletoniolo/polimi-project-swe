package it.polimi.ingsw.server;

import it.polimi.ingsw.controller.MatchController;
import it.polimi.ingsw.event.NetworkTransceiver;
import it.polimi.ingsw.event.lobby.serverToClient.Invited;
import it.polimi.ingsw.event.lobby.serverToClient.UserIDSet;
import it.polimi.ingsw.network.Connection;
import it.polimi.ingsw.network.ConnectionAcceptor;
import it.polimi.ingsw.network.Ports;
import it.polimi.ingsw.network.exceptions.ConnectionException;
import it.polimi.ingsw.utils.Logger;

import java.io.IOException;
import java.net.ServerSocket;
import java.rmi.RemoteException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * A server, started from wherever.
 * <p>
 * This used to be the body of {@code Server.main}, which meant the only way to have one was to run
 * a second program in a second terminal. A player can now hold a game open from inside their own
 * client, and a dedicated server is still the same program it was.
 * <p>
 * <b>One per run, and there is no way to stop it.</b> Nothing underneath can be taken down —
 * the acceptor has no close, its socket is never shut, the RMI name is never unbound and the
 * registry never comes down — so a second one would collide with the first on every port it
 * touches. Quitting the program is the only honest way to end it, and that is what the window asks
 * about before it closes.
 *
 * @author Daniele Toniolo
 */
public final class GameServer {
    /** Claimed before any work, so two quick clicks cannot both get through. */
    private static final AtomicReference<GameServer> RUNNING = new AtomicReference<>();

    private final String advertisedAddress;
    private ConnectionAcceptor acceptor;

    /** Which game each friend at the door was invited to. */
    private final Map<Connection, String> invitedTo = new ConcurrentHashMap<>();

    private GameServer(String advertisedAddress) {
        this.advertisedAddress = advertisedAddress;
    }

    /**
     * Opens the ports and starts answering.
     *
     * @param advertisedAddress the address clients will be told to use. It is baked into the RMI
     *                          stubs handed out, so it has to be an address they can reach
     * @return the running server
     * @throws IllegalStateException if one is already running in this program
     * @throws RemoteException       if RMI cannot export the acceptor
     * @throws ConnectionException   if either port is taken, naming which
     */
    public static GameServer start(String advertisedAddress) throws RemoteException, ConnectionException {
        return start(advertisedAddress, Ports.TCP, Ports.RMI);
    }

    /**
     * The same, on ports of your choosing, so the refusal paths can be exercised without taking
     * the two the game actually uses.
     *
     * @param advertisedAddress the address clients will be told to use
     * @param tcpPort           where the socket transport listens
     * @param rmiPort           where the RMI registry lives
     * @return the running server
     * @throws RemoteException     if RMI cannot export the acceptor
     * @throws ConnectionException if either port is taken, naming which
     */
    public static GameServer start(String advertisedAddress, int tcpPort, int rmiPort)
            throws RemoteException, ConnectionException {
        GameServer server = new GameServer(advertisedAddress);
        if (!RUNNING.compareAndSet(null, server)) {
            throw new IllegalStateException("A server is already running in this program");
        }
        try {
            // Ask for the ports before anything irreversible happens. They are the usual reason
            // hosting fails — a dedicated server already running on the same machine — and finding
            // out here means the attempt can simply be repeated.
            probe(tcpPort);
            probe(rmiPort);

            ConnectionAcceptor.initialize(advertisedAddress);
            server.acceptor = new ConnectionAcceptor(tcpPort, rmiPort);

            // Last, and deliberately: MatchController.setUp can only ever be called once, and it
            // has no way back. Doing it before the ports were open meant a clash left the program
            // unable to host for the rest of its life.
            NetworkTransceiver transceiver = new NetworkTransceiver();
            MatchController.setUp(transceiver);

            server.accept(transceiver);
            Logger.getInstance().logInfo("Server started at address: " + advertisedAddress
                    + " (TCP port: " + tcpPort + "; RMI port: " + rmiPort + ")", false);
            return server;
        } catch (RuntimeException | RemoteException e) {
            RUNNING.set(null);
            throw e;
        }
    }

    /**
     * @return the server this program is running, if it is running one
     */
    public static Optional<GameServer> running() {
        return Optional.ofNullable(RUNNING.get());
    }

    /**
     * @return the address clients were told to use
     */
    public String advertisedAddress() {
        return advertisedAddress;
    }

    /**
     * Lets in a player who did not come through a port, but with a code.
     *
     * @param connection the connection to them, ready to be used
     * @param lobby      the game they were invited to, or {@code null} if there is none any more
     */
    public void admit(Connection connection, String lobby) {
        if (lobby != null) {
            invitedTo.put(connection, lobby);
        }
        acceptor.admit(connection);
    }

    /**
     * Takes connections for as long as the program lives.
     * <p>
     * Not a daemon thread: a dedicated server is nothing but this loop, so {@code main} has to be
     * able to return without the program ending. In a client it makes no difference, because
     * closing the window exits outright.
     */
    private void accept(NetworkTransceiver transceiver) {
        Thread thread = new Thread(() -> {
            while (true) {
                Connection connection = acceptor.accept();
                UUID uuid = UUID.randomUUID();
                transceiver.connect(uuid, connection);
                String lobby = invitedTo.remove(connection);
                if (lobby != null) {
                    // First: the id is what the client waits for before it goes on.
                    transceiver.send(uuid, new Invited(lobby));
                }
                transceiver.send(uuid, new UserIDSet(uuid.toString()));
                Logger.getInstance().logInfo("Connection established with user: " + uuid, false);
            }
        }, "connection-acceptor");
        thread.start();
    }

    /** Binds a port and lets it go again, to find out whether it was free. */
    private static void probe(int port) {
        try (ServerSocket probe = new ServerSocket(port)) {
            probe.getLocalPort();
        } catch (IOException e) {
            throw new ConnectionException("port " + port + " is already in use", e);
        }
    }
}
