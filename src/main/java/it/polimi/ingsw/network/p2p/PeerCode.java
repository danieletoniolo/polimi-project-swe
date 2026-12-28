package it.polimi.ingsw.network.p2p;

import it.polimi.ingsw.network.p2p.BadCodeException.Reason;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.CRC32;

/**
 * What one machine has to know about another to reach it, small enough to paste in a chat.
 * <p>
 * WebRTC describes this in a text of some eight hundred characters, nearly all of which is the same
 * every time. What changes is a name, a password, the fingerprint of a certificate and the
 * addresses to try, so only those travel and the rest is written again at the other end.
 * <p>
 * The letters are the ones Bitcoin uses: no {@code _} or {@code *}, which a chat turns into
 * italics, nothing that looks like something else, and a double click selects the whole of it.
 *
 * @param kind        an invitation or the answer to one
 * @param invite      which invitation this is, or answers
 * @param made        when, to the minute
 * @param user        the name the connection checks go by
 * @param password    what they are signed with
 * @param fingerprint the certificate the other end has to turn up with
 * @param places      where to look for it
 */
record PeerCode(Kind kind, int invite, Instant made, String user, String password, byte[] fingerprint, List<Place> places) {
    enum Kind {
        INVITE("GTi"),
        REPLY("GTr");

        final String mark;

        Kind(String mark) {
            this.mark = mark;
        }
    }

    /**
     * An address to try.
     *
     * @param behindRouter whether it is how a router shows the machine to the world, rather than its own
     */
    record Place(InetAddress address, int port, boolean behindRouter) {
    }

    /** How long a machine is taken to be still waiting for. */
    static final Duration LASTS = Duration.ofMinutes(30);

    private static final int VERSION = 1;
    private static final int MOST_PLACES = 12;
    private static final int FINGERPRINT = 32;
    private static final String LETTERS = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(LETTERS.length());

    /** The only letters ICE allows: these end up inside a text the native library parses. */
    private static final Pattern ICE_WORD = Pattern.compile("[A-Za-z0-9+/]{4,64}");
    private static final Pattern CANDIDATE = Pattern.compile("a=candidate:\\S+ 1 udp \\d+ (\\S+) (\\d+) typ (host|srflx)\\b.*");

    String encode() {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION);
            out.writeShort(invite);
            out.writeInt((int) (made.getEpochSecond() / 60));
            word(out, user);
            word(out, password);
            out.write(fingerprint);
            for (Place place : places) {
                byte[] address = place.address().getAddress();
                out.writeByte((address.length == 16 ? 2 : 0) + (place.behindRouter() ? 1 : 0));
                out.write(address);
                out.writeShort(place.port());
            }
            out.writeInt(sum(kind, bytes.toByteArray(), bytes.size()));
            return kind.mark + letters(bytes.toByteArray());
        } catch (IOException e) {
            throw new IllegalStateException("writing to memory failed", e);
        }
    }

    /**
     * Reads a code somebody pasted.
     *
     * @param pasted   what they pasted, with whatever spaces and line breaks the chat has put in it
     * @param expected what belongs there
     * @param now      the time
     * @throws BadCodeException if it is no use, saying why
     */
    static PeerCode decode(String pasted, Kind expected, Instant now) throws BadCodeException {
        String text = pasted == null ? "" : pasted.replaceAll("[\\s\\u200B-\\u200F\\u2060\\uFEFF]", "");
        if (text.isEmpty()) {
            throw new BadCodeException(Reason.EMPTY);
        }
        Kind kind = Arrays.stream(Kind.values()).filter(one -> text.startsWith(one.mark)).findFirst()
                .orElseThrow(() -> new BadCodeException(Reason.NOT_A_CODE));
        byte[] bytes = bytes(text.substring(kind.mark.length()));
        // A version that writes them differently may also add them up differently, so this one is first;
        // but a damaged code can claim any version, so only the next few are believed.
        if (bytes.length > 0 && bytes[0] > VERSION && bytes[0] < VERSION + 8) {
            throw new BadCodeException(Reason.OTHER_VERSION);
        }
        if (bytes.length < 8 || bytes[0] != VERSION
                || ByteBuffer.wrap(bytes, bytes.length - 4, 4).getInt() != sum(kind, bytes, bytes.length - 4)) {
            throw new BadCodeException(Reason.DAMAGED);
        }
        if (kind != expected) {
            throw new BadCodeException(Reason.WRONG_KIND);
        }
        PeerCode code = parse(kind, ByteBuffer.wrap(bytes, 1, bytes.length - 5));
        if (code.made().plus(LASTS).isBefore(now)) {
            throw new BadCodeException(Reason.EXPIRED);
        }
        return code;
    }

    private static PeerCode parse(Kind kind, ByteBuffer in) throws BadCodeException {
        try {
            int invite = in.getShort() & 0xFFFF;
            Instant made = Instant.ofEpochSecond((in.getInt() & 0xFFFFFFFFL) * 60);
            String user = word(in), password = word(in);
            byte[] fingerprint = new byte[FINGERPRINT];
            in.get(fingerprint);
            List<Place> places = new ArrayList<>();
            while (in.hasRemaining()) {
                int flags = in.get();
                byte[] address = new byte[(flags & 2) != 0 ? 16 : 4];
                in.get(address);
                places.add(new Place(InetAddress.getByAddress(address), in.getShort() & 0xFFFF, (flags & 1) != 0));
            }
            if (places.size() > MOST_PLACES || !ICE_WORD.matcher(user).matches() || !ICE_WORD.matcher(password).matches()) {
                throw new BadCodeException(Reason.DAMAGED);
            }
            return new PeerCode(kind, invite, made, user, password, fingerprint, places);
        } catch (BufferUnderflowException | UnknownHostException e) {
            throw new BadCodeException(Reason.DAMAGED);
        }
    }

    /** Picks out of WebRTC's own description what cannot be written again at the other end. */
    static PeerCode of(Kind kind, int invite, Instant made, String description) {
        String user = null, password = null;
        byte[] fingerprint = null;
        List<Place> places = new ArrayList<>();
        for (String line : description.split("\r?\n")) {
            if (line.startsWith("a=ice-ufrag:")) {
                user = line.substring("a=ice-ufrag:".length());
            } else if (line.startsWith("a=ice-pwd:")) {
                password = line.substring("a=ice-pwd:".length());
            } else if (line.startsWith("a=fingerprint:sha-256 ")) {
                fingerprint = HexFormat.ofDelimiter(":").withUpperCase().parseHex(line.substring("a=fingerprint:sha-256 ".length()));
            } else {
                Matcher candidate = CANDIDATE.matcher(line);
                // A name ending in .local is only good on the network it was made on.
                if (candidate.matches() && !candidate.group(1).endsWith(".local") && places.size() < MOST_PLACES) {
                    Place place = new Place(InetAddress.ofLiteral(candidate.group(1)), Integer.parseInt(candidate.group(2)),
                            candidate.group(3).equals("srflx"));
                    if (places.stream().noneMatch(one -> one.address().equals(place.address()) && one.port() == place.port())) {
                        places.add(place);
                    }
                }
            }
        }
        if (user == null || password == null || fingerprint == null || fingerprint.length != FINGERPRINT) {
            throw new IllegalArgumentException("not a description of a data connection");
        }
        return new PeerCode(kind, invite, made, user, password, fingerprint, places);
    }

    /**
     * The places, each as WebRTC writes it.
     *
     * @param round tells one listing from another: a place already heard of is not looked at again
     */
    List<String> candidates(int round) {
        List<String> lines = new ArrayList<>();
        for (Place place : places) {
            // They were found in the order they are worth trying, a machine's own before its router's.
            int rank = places.size() - lines.size();
            long priority = ((place.behindRouter() ? 100L : 126L) << 24) + (rank << 8) + 255;
            lines.add("candidate:" + (round * MOST_PLACES + rank) + " 1 udp " + priority + " " + place.address().getHostAddress() + " " + place.port()
                    + (place.behindRouter() ? " typ srflx raddr 0.0.0.0 rport 9" : " typ host"));
        }
        return lines;
    }

    /** The same, with one more place to look in. */
    PeerCode with(Place place) {
        if (places.stream().anyMatch(one -> one.address().equals(place.address()) && one.port() == place.port())) {
            return this;
        }
        List<Place> more = new ArrayList<>(places.subList(0, Math.min(places.size(), MOST_PLACES - 1)));
        more.add(place);
        return new PeerCode(kind, invite, made, user, password, fingerprint, more);
    }

    /** Whether any of the places can be found from another network. */
    boolean reachesInternet() {
        InetAddress here = InetAddress.getLoopbackAddress();
        return places.stream().anyMatch(place -> place.behindRouter() || Path.route(here, place.address()) != Path.Route.LOCAL);
    }

    /** WebRTC's own description again. */
    String description() {
        StringBuilder text = new StringBuilder("""
                v=0
                o=- 1 2 IN IP4 127.0.0.1
                s=-
                t=0 0
                a=group:BUNDLE 0
                m=application 9 UDP/DTLS/SCTP webrtc-datachannel
                c=IN IP4 0.0.0.0
                """);
        candidates(0).forEach(candidate -> text.append("a=").append(candidate).append('\n'));
        text.append("a=ice-ufrag:").append(user).append('\n')
                .append("a=ice-pwd:").append(password).append('\n')
                .append("a=fingerprint:sha-256 ").append(HexFormat.ofDelimiter(":").withUpperCase().formatHex(fingerprint)).append('\n')
                .append("a=setup:").append(kind == Kind.INVITE ? "actpass" : "active").append('\n')
                .append("""
                        a=mid:0
                        a=sctp-port:5000
                        a=max-message-size:262144
                        """);
        return text.toString().replace("\n", "\r\n");
    }

    private static void word(DataOutputStream out, String word) throws IOException {
        out.writeByte(word.length());
        out.write(word.getBytes(StandardCharsets.US_ASCII));
    }

    private static String word(ByteBuffer in) throws BadCodeException {
        int length = in.get();
        if (length < 0) {
            throw new BadCodeException(Reason.DAMAGED);
        }
        byte[] word = new byte[length];
        in.get(word);
        return new String(word, StandardCharsets.US_ASCII);
    }

    /** The mark is added up too, or an invitation would pass for an answer with three letters changed. */
    private static int sum(Kind kind, byte[] bytes, int length) {
        CRC32 sum = new CRC32();
        sum.update(kind.mark.getBytes(StandardCharsets.US_ASCII));
        sum.update(bytes, 0, length);
        return (int) sum.getValue();
    }

    private static String letters(byte[] bytes) {
        StringBuilder text = new StringBuilder();
        // The first byte is the version, never zero, so nothing is lost in reading it all as a number.
        for (BigInteger left = new BigInteger(1, bytes); left.signum() > 0; left = left.divide(BASE)) {
            text.append(LETTERS.charAt(left.mod(BASE).intValue()));
        }
        return text.reverse().toString();
    }

    private static byte[] bytes(String text) throws BadCodeException {
        if (text.length() > 1000) {
            throw new BadCodeException(Reason.NOT_A_CODE);
        }
        BigInteger number = BigInteger.ZERO;
        for (char letter : text.toCharArray()) {
            int value = LETTERS.indexOf(letter);
            if (value < 0) {
                throw new BadCodeException(Reason.DAMAGED);
            }
            number = number.multiply(BASE).add(BigInteger.valueOf(value));
        }
        byte[] bytes = number.toByteArray();
        return bytes.length > 1 && bytes[0] == 0 ? Arrays.copyOfRange(bytes, 1, bytes.length) : bytes;
    }
}
