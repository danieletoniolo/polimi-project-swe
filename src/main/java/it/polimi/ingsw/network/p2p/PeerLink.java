package it.polimi.ingsw.network.p2p;

import dev.kastle.webrtc.CreateSessionDescriptionObserver;
import dev.kastle.webrtc.PeerConnectionFactory;
import dev.kastle.webrtc.PeerConnectionObserver;
import dev.kastle.webrtc.RTCAnswerOptions;
import dev.kastle.webrtc.RTCConfiguration;
import dev.kastle.webrtc.RTCDataChannel;
import dev.kastle.webrtc.RTCDataChannelInit;
import dev.kastle.webrtc.RTCIceCandidate;
import dev.kastle.webrtc.RTCIceGatheringState;
import dev.kastle.webrtc.RTCIceServer;
import dev.kastle.webrtc.RTCOfferOptions;
import dev.kastle.webrtc.RTCPeerConnection;
import dev.kastle.webrtc.RTCSdpType;
import dev.kastle.webrtc.RTCSessionDescription;
import dev.kastle.webrtc.RTCStats;
import dev.kastle.webrtc.RTCStatsReport;
import dev.kastle.webrtc.RTCStatsType;
import dev.kastle.webrtc.SetSessionDescriptionObserver;
import it.polimi.ingsw.network.exceptions.ConnectionException;
import it.polimi.ingsw.network.p2p.BadCodeException.Reason;
import it.polimi.ingsw.utils.Logger;

import java.net.InetAddress;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * One end of a connection between two players' machines, from the code to the first event.
 * <p>
 * Neither machine can simply call the other: a home router turns away whoever it was not expecting.
 * It lets in the answer to something that went out, though, so both have to call at once, each
 * knowing where the other is. That is why there are two codes, one each way, and why they go
 * through the players' own chat: there is no server of ours to pass them on.
 */
public final class PeerLink {
    /** Who tells a machine what its address looks like from outside. No event goes through it. */
    private static final String STUN = System.getProperty("galaxytrucker.stun", "stun:stun.l.google.com:19302");

    /** A server that does not answer must not keep the code waiting. */
    private static final Duration LOOKING = Duration.ofSeconds(8);
    private static final Duration NATIVE = Duration.ofSeconds(10);
    private static final Duration KNOCK = Duration.ofSeconds(5);

    /** The router has more to say than most. Without its port the code is still good for most. */
    private static final Duration ASKING = Duration.ofSeconds(5);

    /** An answer can be made as long as the invitation lasts, and be pasted as long again after that. */
    private static final Duration WAITING = PeerCode.LASTS.multipliedBy(2);

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RTCPeerConnection peer;
    private final int invite;
    private final CompletableFuture<Void> looked = new CompletableFuture<>();
    private final CompletableFuture<P2PConnection> open = new CompletableFuture<>();
    private String code;
    private RouterPort port;
    private boolean closed;

    /** The native half, loaded the first time somebody plays this way and kept. */
    private static final class Library {
        private static final PeerConnectionFactory FACTORY = new PeerConnectionFactory();

        // A socket is closed by the system when the program ends. This one has to say it is leaving,
        // or the other side takes ten seconds of silence to believe it.
        static {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> LIVE.forEach(PeerLink::hangUp), "p2p-goodbye"));
        }
    }

    private static final Set<PeerLink> LIVE = ConcurrentHashMap.newKeySet();

    private PeerLink(int invite) {
        this.invite = invite;
        RTCConfiguration configuration = new RTCConfiguration();
        if (!STUN.isBlank()) {
            RTCIceServer server = new RTCIceServer();
            server.urls = List.of(STUN);
            configuration.iceServers.add(server);
        }
        peer = Library.FACTORY.createPeerConnection(configuration, new PeerConnectionObserver() {
            @Override
            public void onIceCandidate(RTCIceCandidate candidate) {
            }

            @Override
            public void onIceGatheringChange(RTCIceGatheringState state) {
                if (state == RTCIceGatheringState.COMPLETE) {
                    looked.complete(null);
                }
            }

            @Override
            public void onDataChannel(RTCDataChannel channel) {
                new P2PConnection(PeerLink.this, channel);
            }
        });
        LIVE.add(this);
    }

    /**
     * Gets ready for one more player, and makes the code to send them. It takes a moment.
     *
     * @throws ConnectionException if this machine cannot do it
     */
    public static PeerLink invite() {
        PeerLink link = new PeerLink(RANDOM.nextInt(0x10000));
        try {
            // It says it is reliable and in order by not saying otherwise.
            new P2PConnection(link, link.peer.createDataChannel("events", new RTCDataChannelInit()));
            RTCSessionDescription offer = link.<RTCSessionDescription>ask(result ->
                    link.peer.createOffer(new RTCOfferOptions(), created(result)));
            link.publish(PeerCode.Kind.INVITE, offer);
            link.keepWaiting();
            return link;
        } catch (RuntimeException e) {
            link.close();
            throw e;
        }
    }

    /**
     * Takes up an invitation, and makes the code to send back. It takes a moment.
     *
     * @param invitation what the host sent
     * @throws BadCodeException    if it is no use
     * @throws ConnectionException if this machine cannot do it
     */
    public static PeerLink join(String invitation) throws BadCodeException {
        PeerCode host = PeerCode.decode(invitation, PeerCode.Kind.INVITE, Instant.now());
        PeerLink link = new PeerLink(host.invite());
        try {
            link.hear(RTCSdpType.OFFER, host);
            RTCSessionDescription answer = link.<RTCSessionDescription>ask(result ->
                    link.peer.createAnswer(new RTCAnswerOptions(), created(result)));
            link.publish(PeerCode.Kind.REPLY, answer);
            link.keepKnocking(host);
            return link;
        } catch (RuntimeException e) {
            link.close();
            throw e;
        }
    }

    /**
     * Goes on calling the host until it answers.
     * <p>
     * The library calls for some fifteen seconds and then takes the place for a dead end, which is
     * long before anybody has pasted a code from a chat. The calls themselves are lost, and that is
     * fine: they are what keeps this side's router expecting something from over there, and it
     * may forget in under a minute. Being told of the same place under a new name starts it again.
     */
    private void keepKnocking(PeerCode host) {
        Thread.ofVirtual().name("p2p-knock").start(() -> {
            try {
                for (int round = 1; !open.isDone(); round++) {
                    Thread.sleep(KNOCK);
                    synchronized (this) {
                        if (!closed && !open.isDone()) {
                            host.candidates(round).forEach(place -> peer.addIceCandidate(new RTCIceCandidate("0", 0, place)));
                        }
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    /** Gives up on whoever has not answered by the time nobody can any more. */
    private void keepWaiting() {
        Thread.ofVirtual().name("p2p-wait").start(() -> {
            try {
                Thread.sleep(WAITING);
                if (!open.isDone()) {
                    close();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
    }

    /** The code to send to the other player. */
    public String code() {
        return code;
    }

    /**
     * Whether the other machine has answered already, before the code has even been sent. On the same
     * network it does, and then the library looks no further: the code has no address for outside.
     */
    public boolean found() {
        return ways(stats()).findAny().isPresent();
    }

    /** Which invitation this is, for telling whose answer has come. */
    int number() {
        return invite;
    }

    /**
     * Gives a host the answer to its invitation.
     *
     * @throws BadCodeException if it is no use, or answers another invitation
     */
    public void answer(String reply) throws BadCodeException {
        answer(PeerCode.decode(reply, PeerCode.Kind.REPLY, Instant.now()));
    }

    void answer(PeerCode guest) throws BadCodeException {
        if (guest.invite() != invite) {
            throw new BadCodeException(Reason.UNKNOWN_INVITE);
        }
        hear(RTCSdpType.ANSWER, guest);
    }

    /**
     * Waits for the two machines to find each other.
     *
     * @throws ConnectionException if they have not by then
     */
    public P2PConnection await(Duration patience) throws InterruptedException {
        try {
            P2PConnection connection = open.get(patience.toMillis(), TimeUnit.MILLISECONDS);
            connection.start();
            return connection;
        } catch (TimeoutException | ExecutionException e) {
            close();
            throw new ConnectionException("the two machines cannot reach each other", e);
        }
    }

    void opened(P2PConnection connection) {
        open.complete(connection);
    }

    /** Gives up on it, whether or not anybody has come. Whoever is waiting is told. */
    public void close() {
        synchronized (this) {
            if (closed) {
                return;
            }
            closed = true;
        }
        open.completeExceptionally(new ConnectionException("closed"));
        // Never from where it may have been called: the library waits for its own threads to be done,
        // and the router takes its time.
        Thread.ofVirtual().name("p2p-close").start(() -> {
            hangUp();
            if (port != null) {
                port.close();
            }
        });
    }

    boolean isClosed() {
        synchronized (this) {
            return closed;
        }
    }

    /** Once only: the library does not forgive closing twice. */
    private void hangUp() {
        if (LIVE.remove(this)) {
            peer.close();
        }
    }

    private void publish(PeerCode.Kind kind, RTCSessionDescription description) {
        // Looked for while the library does its own looking.
        Thread.ofVirtual().name("router-early").start(RouterPort::router);
        this.<Void>ask(result -> peer.setLocalDescription(description, set(result)));
        try {
            looked.get(LOOKING.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            // What has been found so far may well do.
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            throw new ConnectionException("no way out of this machine", e);
        }
        PeerCode found = PeerCode.of(kind, invite, Instant.now(), peer.getLocalDescription().sdp);
        // Two machines on the same network need nothing from the router.
        if (!found()) {
            askRouter(found.places());
        }
        code = (port == null ? found : found.with(port.outside())).encode();
    }

    private void askRouter(List<PeerCode.Place> places) {
        CompletableFuture<Optional<RouterPort>> asked = new CompletableFuture<>();
        Thread.ofVirtual().name("router-ask").start(() -> {
            try {
                asked.complete(RouterPort.open(places));
            } catch (RuntimeException e) {
                asked.completeExceptionally(e);
            }
        });
        Optional<RouterPort> opened = Optional.empty();
        try {
            opened = asked.get(ASKING.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            Logger.getInstance().logInfo("The router was no help: " + e, false);
        }
        if (opened.isEmpty()) {
            // Too late for the code, so it would be open for nobody.
            asked.thenAccept(late -> late.ifPresent(RouterPort::close));
            return;
        }
        synchronized (this) {
            if (!closed) {
                port = opened.get();
                return;
            }
        }
        opened.get().close();
    }

    private void hear(RTCSdpType type, PeerCode code) {
        this.<Void>ask(result -> peer.setRemoteDescription(new RTCSessionDescription(type, code.description()), set(result)));
    }

    /** Which way the two machines found each other, if they still have. */
    Optional<Path> path() {
        Map<String, RTCStats> stats = stats();
        return ways(stats)
                .filter(pair -> Boolean.TRUE.equals(pair.get("nominated")))
                .findFirst()
                .map(pair -> {
                    double answers = number(pair, "responsesReceived");
                    double seconds = answers > 0 ? number(pair, "totalRoundTripTime") / answers : 0;
                    return new Path(Path.route(address(stats, pair, "localCandidateId"), address(stats, pair, "remoteCandidateId")),
                            Duration.ofNanos((long) (seconds * 1e9)));
                });
    }

    /** What the library knows of the connection. Nothing once it is closed. */
    private Map<String, RTCStats> stats() {
        synchronized (this) {
            if (closed) {
                return Map.of();
            }
        }
        return this.<RTCStatsReport>ask(result -> peer.getStats(result::complete)).getStats();
    }

    /**
     * The ways between the two machines on which a call has been answered. Not the ones that have
     * "succeeded": the library goes on calling on each, and until the next answer that one no longer has.
     */
    private static Stream<Map<String, Object>> ways(Map<String, RTCStats> stats) {
        return stats.values().stream()
                .filter(one -> one.getType() == RTCStatsType.CANDIDATE_PAIR)
                .map(RTCStats::getAttributes)
                .filter(pair -> number(pair, "responsesReceived") > 0 && !"failed".equals(pair.get("state")));
    }

    private static double number(Map<String, Object> attributes, String name) {
        return attributes.get(name) instanceof Number number ? number.doubleValue() : 0;
    }

    /** @return null for a place no code had, which the library keeps to itself */
    private static InetAddress address(Map<String, RTCStats> stats, Map<String, Object> pair, String end) {
        Object address = stats.get(String.valueOf(pair.get(end))).getAttributes().get("address");
        return address == null ? null : InetAddress.ofLiteral(address.toString());
    }

    /** Everything in the library answers later, on a thread of its own. */
    private <T> T ask(Consumer<CompletableFuture<T>> question) {
        CompletableFuture<T> result = new CompletableFuture<>();
        question.accept(result);
        try {
            return result.get(NATIVE.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConnectionException("interrupted", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new ConnectionException("the connection library refused", e);
        }
    }

    private static CreateSessionDescriptionObserver created(CompletableFuture<RTCSessionDescription> result) {
        return new CreateSessionDescriptionObserver() {
            @Override
            public void onSuccess(RTCSessionDescription description) {
                result.complete(description);
            }

            @Override
            public void onFailure(String error) {
                result.completeExceptionally(new ConnectionException(error));
            }
        };
    }

    private static SetSessionDescriptionObserver set(CompletableFuture<Void> result) {
        return new SetSessionDescriptionObserver() {
            @Override
            public void onSuccess() {
                result.complete(null);
            }

            @Override
            public void onFailure(String error) {
                result.completeExceptionally(new ConnectionException(error));
            }
        };
    }
}
