package it.polimi.ingsw.network.p2p;

import it.polimi.ingsw.network.p2p.PeerCode.Place;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.IOException;
import java.net.InetAddress;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.prefs.AbstractPreferences;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ports asked of a router made up for it, on this machine: the real one is left alone. */
@Timeout(30)
class RouterPortTest {
    private static final Duration HOUR = Duration.ofHours(1);
    private static final List<Place> HERE = List.of(new Place(InetAddress.ofLiteral("192.168.7.7"), 4000, false),
            new Place(FakeRouter.HOME, 5000, false));

    private final Preferences notes = new Memory();
    private final LeftOpen leftOpen = new LeftOpen(notes);
    private FakeRouter fake;

    @BeforeEach
    void plugIn() throws IOException {
        fake = new FakeRouter();
    }

    @AfterEach
    void unplug() throws IOException {
        fake.close();
    }

    private Optional<Router> upnp() {
        return Upnp.find(FakeRouter.HOME, fake.searchedAt(), Duration.ofMillis(800), leftOpen);
    }

    private RouterPort open(Router router) {
        return RouterPort.open(router, HERE, HOUR).orElseThrow();
    }

    @Test
    @DisplayName("A port is opened to this machine for a time, and closed when it is done with")
    void openedAndClosed() {
        RouterPort port = open(upnp().orElseThrow());
        assertEquals(new Place(InetAddress.ofLiteral("203.0.113.7"), 5000, true), port.outside());
        assertEquals(Map.of(5000, new FakeRouter.Mapping(5000, "127.0.0.1", Upnp.NAME, 3600)), fake.mappings);
        assertEquals("", written(), "the router closes it by itself");
        port.close();
        port.close();
        assertTrue(fake.mappings.isEmpty());
    }

    @Test
    void theSameInTheOtherLanguage() {
        RouterPort port = open(NatPmp.at(fake.natPmpAt()).orElseThrow());
        assertEquals(new Place(InetAddress.ofLiteral("203.0.113.7"), 5000, true), port.outside());
        assertEquals(3600, fake.mappings.get(5000).seconds());
        port.close();
        assertTrue(fake.mappings.isEmpty());
    }

    @Test
    @DisplayName("Where the port is taken another one leads here just as well")
    void taken() {
        fake.taken.add(5000);
        for (Router router : List.of(upnp().orElseThrow(), NatPmp.at(fake.natPmpAt()).orElseThrow())) {
            RouterPort port = open(router);
            assertNotEquals(5000, port.outside().port());
            assertEquals(5000, fake.mappings.get(port.outside().port()).inside());
            port.close();
            assertTrue(fake.mappings.isEmpty());
        }
    }

    @Test
    @DisplayName("It is asked for again before the time is up, and not after it is closed")
    void kept() throws InterruptedException {
        RouterPort port = RouterPort.open(upnp().orElseThrow(), HERE, Duration.ofSeconds(1)).orElseThrow();
        for (int i = 0; i < 100 && fake.asked.get() < 3; i++) {
            Thread.sleep(50);
        }
        assertTrue(fake.asked.get() >= 3);
        port.close();
        int asked = fake.asked.get();
        Thread.sleep(1200);
        assertEquals(asked, fake.asked.get());
        assertTrue(fake.mappings.isEmpty());
    }

    @Test
    @DisplayName("A router that knows no time is written down, whether or not it says so")
    void forGood() {
        for (boolean says : new boolean[]{true, false}) {
            fake.onlyForGood = says;
            fake.forgetsTheTime = !says;
            RouterPort port = open(upnp().orElseThrow());
            assertEquals(0, fake.mappings.get(5000).seconds());
            assertTrue(written().endsWith(" 5000"));
            port.close();
            assertTrue(fake.mappings.isEmpty());
            assertEquals("", written());
        }
    }

    @Test
    @DisplayName("What a crash has left open is closed by the next run, not by one alongside")
    void afterACrash() {
        fake.onlyForGood = true;
        open(upnp().orElseThrow());
        leftOpen.closeAll();
        assertTrue(fake.mappings.containsKey(5000), "the game that opened it is this one, and it is running");

        crash();
        leftOpen.closeAll();
        assertTrue(fake.mappings.isEmpty());
        assertEquals("", written());
    }

    @Test
    @DisplayName("A port that has gone to somebody else since is not closed")
    void notOursAnyMore() {
        fake.onlyForGood = true;
        open(upnp().orElseThrow());
        crash();
        fake.mappings.put(5000, new FakeRouter.Mapping(80, "192.168.7.9", "camera", 0));
        leftOpen.closeAll();
        assertTrue(fake.mappings.containsKey(5000));
        assertEquals("", written());
    }

    @Test
    void aRouterThatDoesNotAnswerIsForAnotherDay() throws IOException {
        fake.onlyForGood = true;
        open(upnp().orElseThrow());
        crash();
        fake.close();
        leftOpen.closeAll();
        assertTrue(written().endsWith(" 5000"));
    }

    @Test
    @DisplayName("Notes nobody can read are thrown away, and do not stop the ones that can be")
    void unreadable() {
        notes.put("routerPorts", "boh\n1 2 3\n999999999 0 http://127.0.0.1:1/ urn x y");
        leftOpen.closeAll();
        assertEquals("", written());
    }

    @Test
    @DisplayName("A router behind another one, or with its line down, opens a port nobody can get to")
    void behindAnother() {
        for (String shared : List.of("192.168.1.4", "10.1.1.1", "100.70.1.1", "0.0.0.0")) {
            fake.outside = shared;
            assertEquals(Optional.empty(), RouterPort.open(upnp().orElseThrow(), HERE, HOUR), shared);
            assertEquals(Optional.empty(), RouterPort.open(NatPmp.at(fake.natPmpAt()).orElseThrow(), HERE, HOUR), shared);
        }
        assertEquals(0, fake.asked.get());
    }

    @Test
    void refusedOrDownIsNoPort() {
        Router router = upnp().orElseThrow();
        fake.refuses = true;
        assertEquals(Optional.empty(), RouterPort.open(router, HERE, HOUR));
        assertEquals(Optional.empty(), NatPmp.at(fake.natPmpAt()));
        assertEquals("", written());
        fake.outside = "";
        assertEquals(Optional.empty(), upnp(), "its line is down");
    }

    @Test
    @DisplayName("Whoever answers may only speak for themselves")
    void elsewhere() {
        String real = fake.page;
        for (String page : List.of(real.replace("127.0.0.1", "localhost"), real.replace("http:", "https:"), "file:///etc/passwd", "not a page")) {
            fake.page = page;
            assertEquals(Optional.empty(), upnp(), page);
        }
    }

    @Test
    void nobodyThere() throws IOException {
        fake.close();
        assertEquals(Optional.empty(), upnp());
        assertEquals(Optional.empty(), NatPmp.at(fake.natPmpAt()));
        assertFalse(RouterPort.router().isPresent(), "a test asks nothing of the network it runs on");
    }

    @Test
    void theWayOutIsReadFromTheSystem() {
        assertEquals(Optional.of(InetAddress.ofLiteral("192.168.1.1")), NatPmp.wayOut("""
                Routing tables

                Internet:
                Destination        Gateway            Flags               Netif Expire
                default            link#22            UCSg                utun4
                default            192.168.1.1        UGScIg                en0
                127                127.0.0.1          UCS                   lo0
                """));
        assertEquals(Optional.of(InetAddress.ofLiteral("10.0.0.138")), NatPmp.wayOut("""
                IPv4 Route Table
                Network Destination        Netmask          Gateway       Interface  Metric
                          0.0.0.0          0.0.0.0       10.0.0.138       10.0.0.21     25
                        127.0.0.0        255.0.0.0         On-link         127.0.0.1    331
                """));
        assertEquals(Optional.empty(), NatPmp.wayOut("nothing of the kind"));
    }

    private String written() {
        return notes.get("routerPorts", "");
    }

    /** As the notes look to the next run: made by a process there is no more. */
    private void crash() {
        notes.put("routerPorts", written().replaceFirst("^\\d+ \\d+", "999999999 0"));
    }

    /** Settings that are nobody's. */
    private static final class Memory extends AbstractPreferences {
        private final Map<String, String> held = new HashMap<>();

        Memory() {
            super(null, "");
        }

        @Override
        protected void putSpi(String key, String value) {
            held.put(key, value);
        }

        @Override
        protected String getSpi(String key) {
            return held.get(key);
        }

        @Override
        protected void removeSpi(String key) {
            held.remove(key);
        }

        @Override
        protected void removeNodeSpi() {
        }

        @Override
        protected String[] keysSpi() {
            return held.keySet().toArray(String[]::new);
        }

        @Override
        protected String[] childrenNamesSpi() {
            return new String[0];
        }

        @Override
        protected AbstractPreferences childSpi(String name) {
            throw new UnsupportedOperationException();
        }

        @Override
        protected void syncSpi() {
        }

        @Override
        protected void flushSpi() {
        }
    }
}
