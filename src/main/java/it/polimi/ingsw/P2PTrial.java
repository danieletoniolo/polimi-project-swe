package it.polimi.ingsw;

import it.polimi.ingsw.event.NetworkTransceiver;
import it.polimi.ingsw.event.internal.ConnectionLost;
import it.polimi.ingsw.event.lobby.clientToServer.SetNickname;
import it.polimi.ingsw.event.lobby.serverToClient.UserIDSet;
import it.polimi.ingsw.event.type.StatusEvent;
import it.polimi.ingsw.network.exceptions.ConnectionException;
import it.polimi.ingsw.network.p2p.BadCodeException;
import it.polimi.ingsw.network.p2p.Invitations;
import it.polimi.ingsw.network.p2p.P2PConnection;
import it.polimi.ingsw.network.p2p.Path;
import it.polimi.ingsw.network.p2p.PeerLink;
import it.polimi.ingsw.server.GameServer;
import it.polimi.ingsw.utils.Logger;

import java.time.Duration;
import java.util.Optional;
import java.util.Scanner;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Tries out playing with no server in between, from two terminals on two computers.
 * <p>
 * It is the game's own server at one end and its own events both ways, so what works here works for
 * the game; what is missing is only the screens. It says which way the two machines found each
 * other, which is the thing that cannot be found out on one machine alone.
 * <pre>
 *   java -cp Client.jar it.polimi.ingsw.P2PTrial ospita
 *   java -cp Client.jar it.polimi.ingsw.P2PTrial entra
 * </pre>
 */
public final class P2PTrial {
    /** The guest has nothing to do but wait for its answer to be pasted at the other end. */
    private static final Duration GUEST_WAITS = Duration.ofMinutes(30);
    private static final Duration HOST_WAITS = Duration.ofSeconds(30);

    private static final Scanner KEYBOARD = new Scanner(System.in);

    private P2PTrial() {
    }

    public static void main(String[] args) throws Exception {
        String role = args.length > 0 ? args[0] : "";
        Logger.getInstance(false, false);
        switch (role) {
            case "ospita" -> host(args.length > 1 ? Integer.parseInt(args[1]) : 2550);
            case "entra" -> join();
            default -> System.out.println("Uso: P2PTrial ospita [porta]  |  P2PTrial entra");
        }
        System.exit(0);
    }

    private static void host(int port) throws Exception {
        GameServer server = GameServer.start("127.0.0.1", port, port + 1);
        Invitations invitations = new Invitations();
        System.out.println("Server acceso su questo computer. A ogni giocatore serve un codice suo.");
        while (true) {
            System.out.println("\n--- CODICE D'INVITO: mandalo a un giocatore ---\n" + invitations.next());
            P2PConnection guest = null;
            while (guest == null) {
                String pasted = ask("\nIncolla qui il codice di risposta (vuoto per finire):");
                if (pasted.isBlank()) {
                    invitations.close();
                    return;
                }
                try {
                    guest = invitations.accept(pasted, HOST_WAITS);
                } catch (BadCodeException e) {
                    System.out.println(why(e));
                } catch (ConnectionException e) {
                    System.out.println(unreachable());
                    break;
                }
            }
            if (guest != null) {
                server.admit(guest);
                System.out.println("COLLEGATO. " + describe(guest.path()));
                watch(guest);
            }
        }
    }

    private static void join() throws Exception {
        PeerLink link = null;
        while (link == null) {
            String pasted = ask("Incolla qui il codice d'invito (vuoto per finire):");
            if (pasted.isBlank()) {
                return;
            }
            try {
                link = PeerLink.join(pasted);
            } catch (BadCodeException e) {
                System.out.println(why(e));
            }
        }
        System.out.println("\n--- CODICE DI RISPOSTA: rimandalo a chi ospita ---\n" + link.code());
        System.out.println("\nAspetto che lo incolli...");

        P2PConnection connection;
        try {
            connection = link.await(GUEST_WAITS);
        } catch (ConnectionException e) {
            System.out.println(unreachable());
            return;
        }
        System.out.println("COLLEGATO. " + describe(connection.path()));

        NetworkTransceiver transceiver = new NetworkTransceiver();
        CompletableFuture<String> id = new CompletableFuture<>();
        CountDownLatch lost = new CountDownLatch(1);
        transceiver.registerListener(event -> {
            if (event instanceof UserIDSet set) {
                id.complete(set.userID());
            } else if (event instanceof ConnectionLost) {
                lost.countDown();
            }
        });
        transceiver.connect(UUID.randomUUID(), connection);
        String user = id.get(15, TimeUnit.SECONDS);
        long asked = System.nanoTime();
        StatusEvent answer = SetNickname.requester(transceiver, new Object())
                .request(new SetNickname(user, "Ospite" + user.substring(0, 4)));
        System.out.printf("Il server del gioco ha risposto (%s) in %.0f ms: gli eventi passano.%n",
                answer.get(), (System.nanoTime() - asked) / 1e6);
        System.out.println("Resto collegato: chiudi con Ctrl+C.");
        while (!lost.await(10, TimeUnit.SECONDS)) {
            System.out.println("  " + describe(connection.path()));
        }
        System.out.println("COLLEGAMENTO CADUTO: chi ospita non risponde più.");
    }

    /** Says when a guest goes, without holding up the next invitation. */
    private static void watch(P2PConnection guest) {
        Thread.ofVirtual().start(() -> {
            try {
                while (guest.isConnected()) {
                    Thread.sleep(1000);
                }
                System.out.println("\nUn giocatore non è più collegato.");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private static String ask(String question) {
        System.out.println(question);
        return KEYBOARD.hasNextLine() ? KEYBOARD.nextLine() : "";
    }

    private static String describe(Optional<Path> path) {
        return path.map(way -> String.format("Strada: %s, andata e ritorno %.1f ms.", switch (way.route()) {
            case LOCAL -> "rete di casa";
            case IPV6 -> "internet, IPv6";
            case IPV4 -> "internet, IPv4 pubblico";
        }, way.roundTrip().toNanos() / 1e6)).orElse("Strada: non si sa.");
    }

    private static String unreachable() {
        return "I due computer non riescono a raggiungersi direttamente. Succede con certe reti: prova a far ospitare l'altro.";
    }

    private static String why(BadCodeException e) {
        return switch (e.reason()) {
            case EMPTY -> "Non hai incollato niente.";
            case NOT_A_CODE -> "Questo non è un codice del gioco: comincia con GTi (invito) o GTr (risposta).";
            case DAMAGED -> "Il codice è incompleto o rovinato: copialo di nuovo per intero.";
            case WRONG_KIND -> "È il codice sbagliato: chi ospita manda quello che comincia con GTi e riceve quello con GTr.";
            case OTHER_VERSION -> "Il codice viene da un'altra versione del gioco: aggiornate tutti e due.";
            case EXPIRED -> "Il codice è troppo vecchio: fattene mandare uno nuovo.";
            case UNKNOWN_INVITE -> "Questa risposta è per un altro invito, o per uno già usato.";
        };
    }
}
