package it.polimi.ingsw.network.p2p;

import it.polimi.ingsw.event.game.HeartBeat;
import it.polimi.ingsw.event.lobby.serverToClient.Lobbies;
import it.polimi.ingsw.event.lobby.serverToClient.UserIDSet;
import it.polimi.ingsw.network.exceptions.DisconnectedConnection;
import it.polimi.ingsw.network.p2p.BadCodeException.Reason;
import org.javatuples.Pair;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Two ends on one machine, connected with the same two codes two players would send each other.
 * Nothing leaves the machine: nobody is asked what it looks like from outside.
 */
@Timeout(60)
class P2PConnectionTest {
    private static final Duration PATIENCE = Duration.ofSeconds(20);

    private final Invitations invitations = new Invitations();
    private final List<P2PConnection> open = new ArrayList<>();

    @BeforeAll
    static void stayAtHome() {
        System.setProperty("galaxytrucker.stun", "");
    }

    @AfterEach
    void hangUp() {
        open.forEach(P2PConnection::disconnect);
        invitations.close();
    }

    private record Pairing(P2PConnection host, P2PConnection guest) {
    }

    private Pairing pair(String invitation) throws Exception {
        PeerLink guest = PeerLink.join(invitation);
        CompletableFuture<P2PConnection> arriving = CompletableFuture.supplyAsync(() -> {
            try {
                return guest.await(PATIENCE);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        });
        P2PConnection host = invitations.accept(guest.code(), PATIENCE);
        open.add(host);
        open.add(arriving.get());
        return new Pairing(host, arriving.get());
    }

    @Test
    void eventsGoBothWaysInOrder() throws Exception {
        Pairing pair = pair(invitations.next());
        for (int i = 0; i < 200; i++) {
            pair.host().send(new UserIDSet("host " + i));
            pair.guest().send(new UserIDSet("guest " + i));
        }
        for (int i = 0; i < 200; i++) {
            assertEquals(new UserIDSet("host " + i), pair.guest().receive());
            assertEquals(new UserIDSet("guest " + i), pair.host().receive());
        }
        assertEquals(Path.Route.LOCAL, pair.host().path().orElseThrow().route());
    }

    @Test
    @DisplayName("An event larger than the channel takes in one message arrives whole, among small ones")
    void aLargeEventIsCutAndPutTogether() throws Exception {
        Pairing pair = pair(invitations.next());
        List<String> names = new ArrayList<>();
        for (int i = 0; i < 40_000; i++) {
            names.add("lobby number " + i);
        }
        Lobbies large = new Lobbies(names, List.of(new Pair<>(1, 2)), List.of(2));
        Thread beside = Thread.ofVirtual().start(() -> {
            for (int i = 0; i < 50; i++) {
                pair.host().send(new HeartBeat());
            }
        });
        pair.host().send(large);
        beside.join();
        int small = 0;
        Lobbies whole = null;
        while (whole == null || small < 50) {
            if (pair.guest().receive() instanceof Lobbies lobbies) {
                whole = lobbies;
            } else {
                small++;
            }
        }
        assertEquals(large, whole);
    }

    @Test
    @DisplayName("Three guests answer in any order, and each answer finds its own invitation")
    void everyGuestHasAnInvitation() throws Exception {
        List<String> codes = new ArrayList<>(List.of(invitations.next(), invitations.next(), invitations.next()));
        Collections.reverse(codes);
        for (String code : codes) {
            Pairing pair = pair(code);
            pair.host().send(new UserIDSet(code));
            assertEquals(new UserIDSet(code), pair.guest().receive());
        }
    }

    @Test
    void anAnswerIsGoodOnce() throws Exception {
        PeerLink guest = PeerLink.join(invitations.next());
        open.add(invitations.accept(guest.code(), PATIENCE));
        assertEquals(Reason.UNKNOWN_INVITE, assertThrows(BadCodeException.class,
                () -> invitations.accept(guest.code(), PATIENCE)).reason());
        assertEquals(Reason.WRONG_KIND, assertThrows(BadCodeException.class,
                () -> PeerLink.join(guest.code())).reason());
        open.add(guest.await(PATIENCE));
    }

    @Test
    @DisplayName("On the same network a guest has found the host before sending anything back")
    void theHostIsFoundBeforeItKnows() throws Exception {
        PeerLink guest = PeerLink.join(invitations.next());
        for (int i = 0; i < 100 && !guest.found(); i++) {
            Thread.sleep(50);
        }
        assertTrue(guest.found());
        guest.close();
        assertFalse(guest.found());
    }

    @Test
    @DisplayName("When one side leaves the other finds out at once, even in the middle of waiting")
    void leavingIsNoticed() throws Exception {
        Pairing pair = pair(invitations.next());
        CompletableFuture<Long> noticed = CompletableFuture.supplyAsync(() -> {
            assertThrows(DisconnectedConnection.class, () -> pair.host().receive());
            return System.nanoTime();
        });
        long left = System.nanoTime();
        pair.guest().disconnect();
        long millis = (noticed.get() - left) / 1_000_000;
        assertTrue(millis < 3000, "it took " + millis + " ms");
        assertThrows(DisconnectedConnection.class, () -> pair.host().send(new HeartBeat()));
        assertTrue(pair.host().path().isEmpty());
    }

    /** Something no peer of ours would send, however well it is packed. */
    private record Stowaway(java.io.File file) implements it.polimi.ingsw.event.type.Event, java.io.Serializable {
    }

    @Test
    void whatIsNotAnEventEndsTheConnection() throws Exception {
        Pairing pair = pair(invitations.next());
        pair.guest().send(new Stowaway(new java.io.File("anything")));
        assertThrows(DisconnectedConnection.class, () -> pair.host().receive());
        assertThrows(DisconnectedConnection.class, () -> pair.host().send(new HeartBeat()));
    }

    @Test
    void moreThanTheLimitEndsTheConnection() throws Exception {
        Pairing pair = pair(invitations.next());
        pair.guest().send(new UserIDSet("x".repeat(P2PConnection.LARGEST)));
        assertThrows(DisconnectedConnection.class, () -> pair.host().receive());
    }
}
