package it.polimi.ingsw.network.p2p;

import it.polimi.ingsw.network.p2p.PeerCode.Place;
import it.polimi.ingsw.utils.LocalAddress;
import it.polimi.ingsw.utils.Logger;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;

/**
 * A port of the router's that leads to this machine, for as long as somebody may come through it.
 * <p>
 * Two machines that call each other at once get past most routers. Not past one that shows a
 * different port to everybody it calls, because then neither side knows where to call. With a port
 * held open on either side the call gets in wherever it comes from.
 * <p>
 * It is asked for with a time, and asked for again while it is needed, so that the router closes it
 * by itself if this program is not there to do it.
 */
final class RouterPort {
    /** "off" for a program that has to leave the router alone, like a test. */
    private static final boolean ALLOWED = !"off".equals(System.getProperty("galaxytrucker.router"));

    private static final Duration LEASE = Duration.ofHours(1);
    private static final Duration LISTENING = Duration.ofSeconds(2);
    private static final Duration LEAVING = Duration.ofSeconds(3);

    /** How long what was found is believed: a laptop goes from one network to another. */
    private static final Duration FRESH = Duration.ofMinutes(5);

    private static final int TRIES = 4;

    static final LeftOpen LEFT_OPEN = new LeftOpen(Preferences.userNodeForPackage(RouterPort.class));

    /** Every one that is open now. The program is not to end before they are closed. */
    private static final Set<RouterPort> OPEN = ConcurrentHashMap.newKeySet();

    static {
        Runtime.getRuntime().addShutdownHook(new Thread(RouterPort::closeEvery, "router-ports"));
    }

    private record Search(List<String> from, Instant when, Optional<Router> found) {
    }

    private static Search last;

    private final Router router;
    private final int inside;
    private volatile Router.Opened opened;

    private RouterPort(Router router, int inside, Router.Opened opened) {
        this.router = router;
        this.inside = inside;
        this.opened = opened;
    }

    /**
     * Has the router send here what arrives at a port of its own.
     *
     * @param places where this machine can be found on its own networks
     * @return empty if there is no router that does, which is nothing out of the ordinary
     */
    static Optional<RouterPort> open(List<Place> places) {
        return router().flatMap(router -> open(router, places, LEASE));
    }

    static Optional<RouterPort> open(Router router, List<Place> places, Duration lease) {
        // A router behind another one opens a port nobody on the internet can get to, and one whose
        // line is down may call itself 0.0.0.0.
        if (router.outside().isAnyLocalAddress() || Path.route(InetAddress.getLoopbackAddress(), router.outside()) == Path.Route.LOCAL) {
            return Optional.empty();
        }
        Optional<Place> here = places.stream().filter(place -> !place.behindRouter() && place.address().equals(router.self())).findFirst();
        if (here.isEmpty()) {
            return Optional.empty();
        }
        int inside = here.get().port();
        int outside = inside;
        for (int i = 0; i < TRIES; i++) {
            try {
                RouterPort port = new RouterPort(router, inside, router.open(inside, outside, lease));
                OPEN.add(port);
                Thread.ofVirtual().name("router-port").start(port::keep);
                return Optional.of(port);
            } catch (Router.PortTaken e) {
                outside = ThreadLocalRandom.current().nextInt(20000, 60000);
            } catch (IOException e) {
                Logger.getInstance().logInfo("The router opens no port: " + e.getMessage(), false);
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    /** The router of this network, if it is one that opens ports. The first time it takes a moment. */
    static synchronized Optional<Router> router() {
        if (!ALLOWED) {
            return Optional.empty();
        }
        List<String> here = LocalAddress.candidates();
        if (last == null || !last.from().equals(here) || last.when().plus(FRESH).isBefore(Instant.now())) {
            last = new Search(here, Instant.now(), search(here));
        }
        return last.found();
    }

    /** Both languages, from every address this machine has, and the first to answer will do. */
    private static Optional<Router> search(List<String> here) {
        List<Callable<Optional<Router>>> ways = new ArrayList<>();
        ways.add(() -> NatPmp.wayOut().flatMap(address -> NatPmp.at(new InetSocketAddress(address, NatPmp.PORT))));
        here.stream().map(InetAddress::ofLiteral).filter(address -> !address.isLoopbackAddress())
                .forEach(address -> ways.add(() -> Upnp.find(address, Upnp.EVERYBODY, LISTENING, LEFT_OPEN)));

        BlockingQueue<Optional<Router>> answers = new LinkedBlockingQueue<>();
        for (Callable<Optional<Router>> way : ways) {
            Thread.ofVirtual().name("router-search").start(() -> {
                Optional<Router> answer = Optional.empty();
                try {
                    answer = way.call();
                } catch (Exception e) {
                    Logger.getInstance().logInfo("Looking for the router: " + e, false);
                }
                answers.add(answer);
            });
        }
        long until = System.nanoTime() + LISTENING.plusSeconds(1).toNanos();
        try {
            for (int i = 0; i < ways.size(); i++) {
                Optional<Router> answer = answers.poll(until - System.nanoTime(), TimeUnit.NANOSECONDS);
                if (answer == null || answer.isPresent()) {
                    return answer == null ? Optional.empty() : answer;
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return Optional.empty();
    }

    /** Where it can be reached from the internet. */
    Place outside() {
        return new Place(router.outside(), opened.port(), true);
    }

    private void keep() {
        try {
            while (true) {
                Duration lasts = opened.lasts();
                Thread.sleep(lasts.isZero() ? LEASE.dividedBy(2) : lasts.dividedBy(2));
                synchronized (this) {
                    if (!OPEN.contains(this)) {
                        return;
                    }
                    try {
                        opened = router.open(inside, opened.port(), lasts.isZero() ? LEASE : lasts);
                    } catch (IOException e) {
                        Logger.getInstance().logInfo("The router did not keep a port open: " + e.getMessage(), false);
                    }
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Has the router close it. It waits for the answer: never on a thread that draws. */
    void close() {
        synchronized (this) {
            if (!OPEN.remove(this)) {
                return;
            }
            try {
                router.close(inside, opened.port());
            } catch (IOException e) {
                Logger.getInstance().logInfo("The router did not close a port: " + e.getMessage(), false);
            }
        }
    }

    private static void closeEvery() {
        List<Thread> closing = OPEN.stream().map(port -> Thread.ofVirtual().start(port::close)).toList();
        long until = System.nanoTime() + LEAVING.toNanos();
        try {
            for (Thread one : closing) {
                one.join(Duration.ofNanos(Math.max(1, until - System.nanoTime())));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
