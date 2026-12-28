package it.polimi.ingsw.network.p2p;

import java.io.IOException;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.Proxy;
import java.net.StandardSocketOptions;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A router that speaks UPnP, which is most of the ones that speak at all: a question shouted to the
 * whole network, a page that says what the router can do, and requests in XML over HTTP.
 * <p>
 * The pages are searched rather than parsed. They come from whatever is on the network, a real XML
 * parser would follow what they point at, and four words out of them are all that is needed.
 */
final class Upnp implements Router {
    /** Where the whole network listens. */
    static final InetSocketAddress EVERYBODY = new InetSocketAddress(InetAddress.ofLiteral("239.255.255.250"), 1900);

    /** What the port is called in the router's own list, where the player may come across it. */
    static final String NAME = "Galaxy Trucker";

    private static final String[] WANTED = {"device:InternetGatewayDevice:1", "device:InternetGatewayDevice:2",
            "service:WANIPConnection:1", "service:WANPPPConnection:1"};
    private static final Pattern LOCATION = Pattern.compile("(?im)^location:\\s*(\\S+)");
    private static final Pattern SERVICE = Pattern.compile("<service>(.*?)</service>", Pattern.DOTALL);
    private static final Pattern CONNECTION = Pattern.compile("urn:schemas-upnp-org:service:WAN(?:IP|PPP)Connection:\\d");
    private static final int LONGEST = 1 << 18, CONNECT = 1500, ANSWER = 3000;

    private static final int INVALID = 402, NO_SUCH = 714, TAKEN = 718, ONLY_FOR_GOOD = 725;

    /** A request it understood and turned down. */
    private static final class Refused extends IOException {
        private static final long serialVersionUID = 1L;
        private final int why;

        Refused(int why) {
            super("the router refused, with " + why);
            this.why = why;
        }
    }

    private final URI control;
    private final String service;
    private final InetAddress self;
    private final LeftOpen leftOpen;
    private InetAddress outside;

    Upnp(URI control, String service, InetAddress self, LeftOpen leftOpen) {
        this.control = control;
        this.service = service;
        this.self = self;
        this.leftOpen = leftOpen;
    }

    /**
     * Looks for one from one of this machine's addresses.
     *
     * @param self     the address to ask from
     * @param group    where to ask
     * @param patience how long to listen for
     */
    static Optional<Router> find(InetAddress self, InetSocketAddress group, Duration patience, LeftOpen leftOpen) {
        long until = System.nanoTime() + patience.toNanos();
        try (DatagramSocket socket = new DatagramSocket(new InetSocketAddress(self, 0))) {
            socket.setOption(StandardSocketOptions.IP_MULTICAST_IF, NetworkInterface.getByInetAddress(self));
            for (String wanted : WANTED) {
                byte[] question = ("M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 1\r\nST: urn:schemas-upnp-org:"
                        + wanted + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
                socket.send(new DatagramPacket(question, question.length, group));
            }
            Set<String> seen = new HashSet<>();
            for (long left; (left = (until - System.nanoTime()) / 1_000_000) > 0; ) {
                DatagramPacket packet = new DatagramPacket(new byte[2048], 2048);
                socket.setSoTimeout((int) left);
                socket.receive(packet);
                Matcher location = LOCATION.matcher(new String(packet.getData(), 0, packet.getLength(), StandardCharsets.ISO_8859_1));
                if (location.find() && seen.add(location.group(1))) {
                    Optional<Router> router = describedAt(location.group(1), packet.getAddress(), self, leftOpen);
                    if (router.isPresent()) {
                        return router;
                    }
                }
            }
        } catch (IOException e) {
            // Nobody has answered in time, or this address is no way to ask.
        }
        return Optional.empty();
    }

    /** @param sender who said so. Only what is said about oneself is believed */
    private static Optional<Router> describedAt(String location, InetAddress sender, InetAddress self, LeftOpen leftOpen) {
        try {
            URI page = URI.create(location);
            if (!isAt(page, sender)) {
                return Optional.empty();
            }
            Matcher services = SERVICE.matcher(fetch(page, null, null));
            while (services.find()) {
                Matcher type = CONNECTION.matcher(services.group(1));
                Optional<String> path = word(services.group(1), "controlURL");
                if (type.find() && path.isPresent()) {
                    URI control = page.resolve(path.get());
                    if (isAt(control, sender)) {
                        Upnp router = new Upnp(control, type.group(), self, leftOpen);
                        router.outside = InetAddress.ofLiteral(router.ask("GetExternalIPAddress", Map.of(), "NewExternalIPAddress").orElse(""));
                        return Optional.of(router);
                    }
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            // Something that is not a router, or a router whose line is down.
        }
        return Optional.empty();
    }

    private static boolean isAt(URI page, InetAddress sender) {
        return "http".equals(page.getScheme()) && sender.getHostAddress().equals(page.getHost());
    }

    @Override
    public InetAddress outside() {
        return outside;
    }

    @Override
    public InetAddress self() {
        return self;
    }

    @Override
    public Opened open(int inside, int outside, Duration time) throws IOException {
        // Written down before it is known to be needed: a crash does not wait for the answer.
        leftOpen.add(this, outside);
        try {
            if (add(inside, outside, time)) {
                leftOpen.remove(this, outside);
                return new Opened(outside, time);
            }
            return new Opened(outside, Duration.ZERO);
        } catch (Refused e) {
            leftOpen.remove(this, outside);
            throw e.why == TAKEN ? new PortTaken(e.getMessage()) : e;
        }
    }

    /** @return whether it will close it by itself */
    private boolean add(int inside, int outside, Duration time) throws IOException {
        Map<String, Object> mapping = new LinkedHashMap<>();
        mapping.put("NewRemoteHost", "");
        mapping.put("NewExternalPort", outside);
        mapping.put("NewProtocol", "UDP");
        mapping.put("NewInternalPort", inside);
        mapping.put("NewInternalClient", self.getHostAddress());
        mapping.put("NewEnabled", 1);
        mapping.put("NewPortMappingDescription", NAME);
        mapping.put("NewLeaseDuration", time.toSeconds());
        try {
            ask("AddPortMapping", mapping, null);
        } catch (Refused e) {
            if (e.why != ONLY_FOR_GOOD && e.why != INVALID) {
                throw e;
            }
            mapping.put("NewLeaseDuration", 0);
            ask("AddPortMapping", mapping, null);
            return false;
        }
        try {
            // Some take the time without a word and forget about it.
            return !ask("GetSpecificPortMappingEntry", entry(outside), "NewLeaseDuration").orElse("").equals("0");
        } catch (IOException e) {
            return true;
        }
    }

    @Override
    public void close(int inside, int outside) throws IOException {
        try {
            ask("DeletePortMapping", entry(outside), null);
        } catch (Refused e) {
            if (e.why != NO_SUCH) {
                throw e;
            }
        }
        leftOpen.remove(this, outside);
    }

    /** Whether what that port leads to is still this machine, by the name this game gives it. */
    boolean isOurs(int outside) throws IOException {
        try {
            String answer = call("GetSpecificPortMappingEntry", entry(outside));
            return word(answer, "NewPortMappingDescription").equals(Optional.of(NAME))
                    && word(answer, "NewInternalClient").equals(Optional.of(self.getHostAddress()));
        } catch (Refused e) {
            return false;
        }
    }

    URI control() {
        return control;
    }

    String service() {
        return service;
    }

    private static Map<String, Object> entry(int outside) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("NewRemoteHost", "");
        entry.put("NewExternalPort", outside);
        entry.put("NewProtocol", "UDP");
        return entry;
    }

    private Optional<String> ask(String action, Map<String, Object> with, String wanted) throws IOException {
        String answer = call(action, with);
        return wanted == null ? Optional.empty() : word(answer, wanted);
    }

    private String call(String action, Map<String, Object> with) throws IOException {
        StringBuilder text = new StringBuilder("""
                <?xml version="1.0"?>
                <s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/"><s:Body>""");
        text.append("<u:").append(action).append(" xmlns:u=\"").append(service).append("\">");
        with.forEach((name, value) -> text.append('<').append(name).append('>').append(value).append("</").append(name).append('>'));
        text.append("</u:").append(action).append("></s:Body></s:Envelope>");
        return fetch(control, '"' + service + '#' + action + '"', text.toString().getBytes(StandardCharsets.UTF_8));
    }

    /** @param action what is asked, and {@code body} with what. Both null to read a page */
    private static String fetch(URI at, String action, byte[] body) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) at.toURL().openConnection(Proxy.NO_PROXY);
        connection.setConnectTimeout(CONNECT);
        connection.setReadTimeout(ANSWER);
        connection.setInstanceFollowRedirects(false);
        connection.setUseCaches(false);
        if (body != null) {
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"");
            connection.setRequestProperty("SOAPAction", action);
            connection.setFixedLengthStreamingMode(body.length);
            connection.getOutputStream().write(body);
        }
        boolean refused = connection.getResponseCode() >= 400;
        try (InputStream in = refused ? connection.getErrorStream() : connection.getInputStream()) {
            String page = in == null ? "" : new String(in.readNBytes(LONGEST), StandardCharsets.UTF_8);
            if (refused) {
                throw new Refused(word(page, "errorCode").filter(code -> code.matches("\\d{1,4}")).map(Integer::parseInt).orElse(connection.getResponseCode()));
            }
            return page;
        }
    }

    /** What a page has between a name and its end. */
    private static Optional<String> word(String page, String name) {
        Matcher word = Pattern.compile("<" + name + "(?:\\s[^>]*)?>\\s*([^<]*?)\\s*</" + name + ">").matcher(page);
        return word.find() ? Optional.of(word.group(1).replace("&amp;", "&")) : Optional.empty();
    }
}
