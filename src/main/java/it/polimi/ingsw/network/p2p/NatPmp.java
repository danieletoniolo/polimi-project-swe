package it.polimi.ingsw.network.p2p;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A router that speaks NAT-PMP, the smaller of the two languages: a dozen bytes each way, and
 * every port it opens has a time (RFC 6886).
 */
final class NatPmp implements Router {
    static final int PORT = 5351;

    /** How long each question waits for an answer before it is asked again. */
    private static final int[] PATIENCE = {250, 500, 1000};
    private static final int OUTSIDE = 0, OPEN_UDP = 1, ANSWER = 128;

    /** The way out, as the systems with a {@code netstat} print it: macOS by name, Windows by number. */
    private static final Pattern WAY_OUT = Pattern.compile("(?m)^\\s*(?:default|0\\.0\\.0\\.0\\s+0\\.0\\.0\\.0)\\s+(\\d+(?:\\.\\d+){3})\\s");

    /** The same on Linux: a name, all zeros, and the address as a number written backwards. */
    private static final Pattern WAY_OUT_LINUX = Pattern.compile("(?m)^\\S+\\t00000000\\t([0-9A-F]{8})\\t");

    private final InetSocketAddress address;
    private final InetAddress outside;
    private final InetAddress self;

    private NatPmp(InetSocketAddress address) throws IOException {
        this.address = address;
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.connect(address);
            self = socket.getLocalAddress();
        }
        byte[] four = new byte[4];
        ask(new byte[]{0, OUTSIDE}, 12).get(8, four);
        outside = InetAddress.getByAddress(four);
    }

    /** Asks whether there is one there. */
    static Optional<Router> at(InetSocketAddress address) {
        try {
            return Optional.of(new NatPmp(address));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    /** Where this machine sends what is not for its own network. */
    static Optional<InetAddress> wayOut() {
        try {
            Path linux = Path.of("/proc/net/route");
            if (Files.exists(linux)) {
                Matcher line = WAY_OUT_LINUX.matcher(Files.readString(linux));
                return line.find() ? Optional.of(InetAddress.getByAddress(
                        ByteBuffer.allocate(4).putInt(Integer.reverseBytes(Integer.parseUnsignedInt(line.group(1), 16))).array())) : Optional.empty();
            }
            return wayOut(output("netstat", "-rn"));
        } catch (IOException e) {
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    static Optional<InetAddress> wayOut(String table) {
        Matcher line = WAY_OUT.matcher(table);
        return line.find() ? Optional.of(InetAddress.ofLiteral(line.group(1))) : Optional.empty();
    }

    private static String output(String... command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        process.getOutputStream().close();
        String said = new String(process.getInputStream().readAllBytes());
        process.waitFor(1, TimeUnit.SECONDS);
        return said;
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
        ByteBuffer answer = ask(request(inside, outside, (int) time.toSeconds()), 16);
        return new Opened(answer.getShort(10) & 0xFFFF, Duration.ofSeconds(Math.max(1, answer.getInt(12) & 0xFFFFFFFFL)));
    }

    /** It goes by the port here: no time left, and none asked for on the other side, means close it. */
    @Override
    public void close(int inside, int outside) throws IOException {
        ask(request(inside, 0, 0), 16);
    }

    private static byte[] request(int inside, int outside, int seconds) {
        return ByteBuffer.allocate(12).put((byte) 0).put((byte) OPEN_UDP).putShort((short) 0)
                .putShort((short) inside).putShort((short) outside).putInt(seconds).array();
    }

    private ByteBuffer ask(byte[] question, int length) throws IOException {
        try (DatagramSocket socket = new DatagramSocket()) {
            // Connected, it hears nobody else, and it is told at once if there is nothing at that port.
            socket.connect(address);
            for (int wait : PATIENCE) {
                socket.send(new DatagramPacket(question, question.length));
                long until = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(wait);
                for (long left = wait; left > 0; left = TimeUnit.NANOSECONDS.toMillis(until - System.nanoTime())) {
                    DatagramPacket packet = new DatagramPacket(new byte[64], 64);
                    socket.setSoTimeout((int) left);
                    try {
                        socket.receive(packet);
                    } catch (SocketTimeoutException e) {
                        break;
                    }
                    ByteBuffer answer = ByteBuffer.wrap(packet.getData(), 0, packet.getLength());
                    if (packet.getLength() < 4 || answer.get(0) != 0 || (answer.get(1) & 0xFF) != ANSWER + question[1]) {
                        continue;
                    }
                    if (answer.getShort(2) != 0 || packet.getLength() < length) {
                        throw new IOException("the router refused, with " + answer.getShort(2));
                    }
                    return answer;
                }
            }
        }
        throw new IOException("no answer from the router");
    }
}
