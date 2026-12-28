package it.polimi.ingsw.network.p2p;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** A router on this machine that opens ports only on paper, and can be as awkward as the real ones. */
final class FakeRouter implements AutoCloseable {
    static final InetAddress HOME = InetAddress.getLoopbackAddress();

    record Mapping(int inside, String client, String name, long seconds) {
    }

    final Map<Integer, Mapping> mappings = new ConcurrentHashMap<>();
    final AtomicInteger asked = new AtomicInteger();
    final Set<Integer> taken = ConcurrentHashMap.newKeySet();
    String outside = "203.0.113.7";
    String page;
    boolean onlyForGood, forgetsTheTime, refuses;

    private final DatagramSocket search = new DatagramSocket(0, HOME), pmp = new DatagramSocket(0, HOME);
    private final ServerSocket web = new ServerSocket(0, 20, HOME);

    /** Kept from the start: a closed socket no longer says where it was. */
    private final InetSocketAddress searchedAt = new InetSocketAddress(HOME, search.getLocalPort()), natPmpAt = new InetSocketAddress(HOME, pmp.getLocalPort());

    FakeRouter() throws IOException {
        page = "http://127.0.0.1:" + web.getLocalPort() + "/rootDesc.xml";
        Thread.ofVirtual().start(() -> answer(search, question -> ("HTTP/1.1 200 OK\r\nST: urn:schemas-upnp-org:device:InternetGatewayDevice:1\r\nLocation: "
                + page + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII)));
        Thread.ofVirtual().start(() -> answer(pmp, this::natPmp));
        Thread.ofVirtual().start(this::serve);
    }

    InetSocketAddress searchedAt() {
        return searchedAt;
    }

    InetSocketAddress natPmpAt() {
        return natPmpAt;
    }

    private interface Answer {
        byte[] to(byte[] question);
    }

    private static void answer(DatagramSocket socket, Answer answer) {
        try {
            while (true) {
                DatagramPacket packet = new DatagramPacket(new byte[2048], 2048);
                socket.receive(packet);
                byte[] said = answer.to(java.util.Arrays.copyOf(packet.getData(), packet.getLength()));
                socket.send(new DatagramPacket(said, said.length, packet.getSocketAddress()));
            }
        } catch (IOException e) {
            // Closed: the test is over.
        }
    }

    private byte[] natPmp(byte[] question) {
        ByteBuffer in = ByteBuffer.wrap(question);
        ByteBuffer out = ByteBuffer.allocate(question[1] == 0 ? 12 : 16);
        out.put((byte) 0).put((byte) (128 + question[1])).putShort((short) (refuses ? 2 : 0)).putInt(1);
        if (question[1] == 0) {
            return out.put(InetAddress.ofLiteral(outside).getAddress()).array();
        }
        int inside = in.getShort(4) & 0xFFFF, wanted = in.getShort(6) & 0xFFFF, seconds = in.getInt(8);
        if (seconds == 0) {
            mappings.values().removeIf(one -> one.inside() == inside);
            return out.putShort((short) inside).putShort((short) 0).putInt(0).array();
        }
        asked.incrementAndGet();
        int port = taken.contains(wanted) ? wanted + 1 : wanted;
        mappings.put(port, new Mapping(inside, "127.0.0.1", "", seconds));
        return out.putShort((short) inside).putShort((short) port).putInt(seconds).array();
    }

    private void serve() {
        try {
            while (true) {
                try (Socket caller = web.accept()) {
                    String request = read(caller.getInputStream());
                    String body = request.startsWith("GET") ? description() : control(request);
                    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                    String status = body.contains("<errorCode>") ? "500 Internal Server Error" : "200 OK";
                    caller.getOutputStream().write(("HTTP/1.1 " + status + "\r\nContent-Length: " + bytes.length + "\r\nConnection: close\r\n\r\n").getBytes());
                    caller.getOutputStream().write(bytes);
                }
            }
        } catch (IOException e) {
            // Closed: the test is over.
        }
    }

    private static String read(InputStream in) throws IOException {
        ByteArrayOutputStream head = new ByteArrayOutputStream();
        while (!head.toString().endsWith("\r\n\r\n")) {
            head.write(in.read());
        }
        Matcher length = Pattern.compile("(?i)content-length: (\\d+)").matcher(head.toString());
        return head + (length.find() ? new String(in.readNBytes(Integer.parseInt(length.group(1)))) : "");
    }

    /** As they come: other services first, and the one that counts three devices down. */
    private String description() {
        return """
                <?xml version="1.0"?><root xmlns="urn:schemas-upnp-org:device-1-0"><device>
                <serviceList><service><serviceType>urn:schemas-upnp-org:service:Layer3Forwarding:1</serviceType><controlURL>/wrong</controlURL></service></serviceList>
                <deviceList><device><deviceList><device><serviceList>
                <service>
                  <serviceType>urn:schemas-upnp-org:service:WANIPConnection:1</serviceType>
                  <controlURL>/ctl?a=1&amp;b=2</controlURL>
                </service></serviceList></device></deviceList></device></deviceList></device></root>""";
    }

    private String control(String request) {
        if (!request.startsWith("POST /ctl?a=1&b=2 ")) {
            return error(401);
        }
        if (request.contains("#GetExternalIPAddress\"")) {
            return "<NewExternalIPAddress>" + outside + "</NewExternalIPAddress>";
        }
        int port = Integer.parseInt(word(request, "NewExternalPort"));
        Mapping there = mappings.get(port);
        if (request.contains("#AddPortMapping\"")) {
            asked.incrementAndGet();
            long seconds = Long.parseLong(word(request, "NewLeaseDuration"));
            if (refuses) {
                return error(606);
            }
            if (taken.contains(port)) {
                return error(718);
            }
            if (onlyForGood && seconds != 0) {
                return error(725);
            }
            mappings.put(port, new Mapping(Integer.parseInt(word(request, "NewInternalPort")), word(request, "NewInternalClient"),
                    word(request, "NewPortMappingDescription"), forgetsTheTime ? 0 : seconds));
            return "<ok/>";
        }
        if (there == null) {
            return error(714);
        }
        if (request.contains("#DeletePortMapping\"")) {
            mappings.remove(port);
            return "<ok/>";
        }
        return "<NewInternalPort>" + there.inside() + "</NewInternalPort><NewInternalClient>" + there.client() + "</NewInternalClient><NewPortMappingDescription>"
                + there.name() + "</NewPortMappingDescription><NewLeaseDuration>" + there.seconds() + "</NewLeaseDuration>";
    }

    private static String error(int code) {
        return "<s:Fault><errorCode>" + code + "</errorCode></s:Fault>";
    }

    private static String word(String request, String name) {
        Matcher word = Pattern.compile("<" + name + ">(.*?)</" + name + ">").matcher(request);
        return word.find() ? word.group(1) : "";
    }

    @Override
    public void close() throws IOException {
        search.close();
        pmp.close();
        web.close();
    }
}
