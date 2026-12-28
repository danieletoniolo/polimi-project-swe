package it.polimi.ingsw.network.p2p;

import it.polimi.ingsw.network.p2p.BadCodeException.Reason;
import it.polimi.ingsw.network.p2p.PeerCode.Kind;
import it.polimi.ingsw.network.p2p.PeerCode.Place;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The codes go through a chat, by hand. What comes back is whatever somebody managed to copy, and
 * they have to be told what to do about it.
 * <p>
 * The addresses are the ones set aside for documentation.
 */
class PeerCodeTest {
    private static final Instant NOW = Instant.parse("2026-12-25T12:00:00Z");

    private static final List<Place> PLACES = List.of(
            new Place(InetAddress.ofLiteral("192.168.1.20"), 50000, false),
            new Place(InetAddress.ofLiteral("2001:db8::17"), 50001, false),
            new Place(InetAddress.ofLiteral("203.0.113.9"), 61234, true));

    private static PeerCode code(Kind kind) {
        byte[] fingerprint = new byte[32];
        for (int i = 0; i < fingerprint.length; i++) {
            fingerprint[i] = (byte) (i * 7);
        }
        return new PeerCode(kind, 0xBEEF, NOW, "eG0L", "NrWAdmXx9sDufh8Tu3NKx/m+", fingerprint, PLACES);
    }

    private static Reason refusal(String pasted, Kind expected, Instant now) {
        return assertThrows(BadCodeException.class, () -> PeerCode.decode(pasted, expected, now)).reason();
    }

    @Test
    void whatGoesInComesOut() throws BadCodeException {
        for (Kind kind : Kind.values()) {
            PeerCode sent = code(kind);
            PeerCode read = PeerCode.decode(sent.encode(), kind, NOW);
            assertEquals(sent.invite(), read.invite());
            assertEquals(sent.made(), read.made());
            assertEquals(sent.user(), read.user());
            assertEquals(sent.password(), read.password());
            assertArrayEquals(sent.fingerprint(), read.fingerprint());
            assertEquals(sent.places(), read.places());
        }
    }

    @Test
    @DisplayName("It fits in a message and has nothing in it a chat would take for formatting")
    void itSurvivesAChat() throws BadCodeException {
        String text = code(Kind.INVITE).encode();
        assertTrue(text.length() < 200, "too long to paste: " + text.length());
        assertTrue(text.matches("[A-Za-z0-9]+"), text);
        String folded = " " + text.substring(0, 40) + "\n" + text.substring(40, 90) + " \u200B" + text.substring(90) + "\r\n";
        assertEquals(PLACES, PeerCode.decode(folded, Kind.INVITE, NOW).places());
    }

    @Test
    void whatIsWrongWithItIsSaid() {
        String invite = code(Kind.INVITE).encode();
        assertEquals(Reason.EMPTY, refusal(null, Kind.INVITE, NOW));
        assertEquals(Reason.EMPTY, refusal(" \n ", Kind.INVITE, NOW));
        assertEquals(Reason.NOT_A_CODE, refusal("ciao, mi mandi il codice?", Kind.INVITE, NOW));
        assertEquals(Reason.WRONG_KIND, refusal(invite, Kind.REPLY, NOW));
        assertEquals(Reason.EXPIRED, refusal(invite, Kind.INVITE, NOW.plus(PeerCode.LASTS).plusSeconds(1)));
    }

    @Test
    @DisplayName("Cut anywhere, or with any one letter changed, it is damaged and never something else")
    void aDamagedCodeIsNeverTakenForAGoodOne() {
        String invite = code(Kind.INVITE).encode();
        for (int length = 3; length < invite.length(); length++) {
            assertDamaged(invite.substring(0, length));
        }
        for (int at = 3; at < invite.length(); at++) {
            char other = invite.charAt(at) == 'z' ? 'y' : 'z';
            assertDamaged(invite.substring(0, at) + other + invite.substring(at + 1));
        }
        assertDamaged("GTr" + invite.substring(3));
    }

    /** A cut code can look like a later version's; asking for another copy is as good an answer. */
    private static void assertDamaged(String pasted) {
        Reason reason = refusal(pasted, Kind.INVITE, NOW);
        assertTrue(reason == Reason.DAMAGED || reason == Reason.OTHER_VERSION, reason + " for " + pasted);
    }

    @Test
    void theDescriptionIsWrittenAgainAtTheOtherEnd() throws BadCodeException {
        PeerCode sent = code(Kind.INVITE);
        PeerCode again = PeerCode.of(Kind.INVITE, sent.invite(), NOW, PeerCode.decode(sent.encode(), Kind.INVITE, NOW).description());
        assertEquals(sent.places(), again.places());
        assertEquals(sent.password(), again.password());
        assertArrayEquals(sent.fingerprint(), again.fingerprint());
    }

    @Test
    @DisplayName("A name with a line break in it would write lines of its own into the description")
    void nothingCanBeSlippedIntoTheDescription() {
        PeerCode sent = code(Kind.INVITE);
        String crooked = new PeerCode(sent.kind(), sent.invite(), sent.made(), "abcd\r\na=x", sent.password(),
                sent.fingerprint(), sent.places()).encode();
        assertEquals(Reason.DAMAGED, refusal(crooked, Kind.INVITE, NOW));
    }

    @Test
    void theWayIsNamedByWhereItLeads() {
        assertEquals(Path.Route.LOCAL, route("192.168.1.2", "192.168.1.20"));
        assertEquals(Path.Route.LOCAL, route("100.64.0.1", "100.100.1.1"));
        assertEquals(Path.Route.IPV4, route("192.168.1.2", "203.0.113.9"));
        assertEquals(Path.Route.IPV6, route("2001:db8:1::2", "2001:db8:2::3"));
        assertEquals(Path.Route.LOCAL, route("2001:db8:1::2", "2001:db8:1::3"));
        assertEquals(Path.Route.LOCAL, route("fd00::1", "fd00:1::1"));
        // A strict router calls from a place that was in no code, and the library does not say which.
        assertEquals(Path.Route.IPV4, Path.route(InetAddress.ofLiteral("192.168.1.2"), null));
        assertEquals(Path.Route.IPV6, Path.route(InetAddress.ofLiteral("2001:db8:1::2"), null));
        assertEquals(Duration.ofMinutes(30), PeerCode.LASTS);
    }

    @Test
    @DisplayName("A code with only addresses of the house in it is no use to a friend in another one")
    void aCodeSaysWhetherItLeadsOutside() {
        for (String home : List.of("192.168.1.2", "10.0.0.7", "fd00::1", "100.64.0.9")) {
            assertFalse(Invitations.reachesInternet(from(new Place(InetAddress.ofLiteral(home), 5000, false))), home);
        }
        assertTrue(Invitations.reachesInternet(from(new Place(InetAddress.ofLiteral("203.0.113.9"), 5000, true))));
        assertTrue(Invitations.reachesInternet(from(new Place(InetAddress.ofLiteral("2001:db8:1::2"), 5000, false))));
    }

    /** An invitation made just now from there. */
    private static String from(Place place) {
        PeerCode any = code(Kind.INVITE);
        return new PeerCode(Kind.INVITE, 1, Instant.now(), any.user(), any.password(), any.fingerprint(), List.of(place)).encode();
    }

    @Test
    @DisplayName("The router's port is one more place to look in, unless it is there already")
    void onePlaceMore() throws BadCodeException {
        PeerCode code = code(Kind.INVITE);
        Place port = new Place(InetAddress.ofLiteral("198.51.100.4"), 41000, true);
        PeerCode more = PeerCode.decode(code.with(port).encode(), Kind.INVITE, NOW);
        assertEquals(code.places().size() + 1, more.places().size());
        assertEquals(port, more.places().getLast());
        assertEquals(more.places(), more.with(port).places());
        for (int i = 0; i < 20; i++) {
            more = more.with(new Place(port.address(), 42000 + i, true));
        }
        assertEquals(42019, PeerCode.decode(more.encode(), Kind.INVITE, NOW).places().getLast().port(), "a full code is still one that can be read");
    }

    private static Path.Route route(String here, String there) {
        return Path.route(InetAddress.ofLiteral(here), InetAddress.ofLiteral(there));
    }
}
