package it.polimi.ingsw.utils;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;

/**
 * The address to hand other players when hosting a game.
 * <p>
 * Nothing in the game used to work this out, because a server was always started by somebody who
 * already knew where it was. A host does not: they need to be told what to read out.
 * <p>
 * This is a suggestion, not an answer. Only the host knows whether the others are on the same
 * network, on a tunnel, or somewhere that needs a public address, so what comes out of here is
 * offered as a default and can be replaced.
 *
 * @author Daniele Toniolo
 */
public final class LocalAddress {
    /** Interfaces that usually carry the traffic, ahead of the ones that usually do not. */
    private static final List<String> REAL = List.of("en", "eth", "wlan", "wlp", "enp", "wl");
    private static final List<String> VIRTUAL = List.of("utun", "tun", "tap", "bridge", "vmnet",
            "docker", "veth", "vboxnet", "awdl", "llw");

    private LocalAddress() {
    }

    /**
     * @return the address most likely to be the one other players can reach, falling back to
     *         loopback, which is the honest answer when everybody is playing on this machine
     */
    public static String best() {
        List<String> found = candidates();
        return found.isEmpty() ? "127.0.0.1" : found.getFirst();
    }

    /**
     * Every address this machine could plausibly be reached at, best first.
     * <p>
     * A machine running Docker or a VPN has addresses nobody else can reach, and they sort below
     * the ones on a real network card. {@code InetAddress.getLocalHost()} is not consulted at all:
     * on Debian it answers {@code 127.0.1.1}, and on a machine with no resolver it can block.
     *
     * @return the addresses, best first, always with loopback at the end
     */
    public static List<String> candidates() {
        List<NetworkInterface> interfaces = new ArrayList<>();
        try {
            Enumeration<NetworkInterface> all = NetworkInterface.getNetworkInterfaces();
            while (all != null && all.hasMoreElements()) {
                interfaces.add(all.nextElement());
            }
        } catch (SocketException e) {
            Logger.getInstance().logWarning("Could not read the network interfaces: " + e, false);
        }

        List<String> addresses = interfaces.stream()
                .filter(LocalAddress::usable)
                .sorted(Comparator.comparingInt(LocalAddress::rank))
                .flatMap(network -> network.getInterfaceAddresses().stream()
                        .map(java.net.InterfaceAddress::getAddress)
                        .filter(Inet4Address.class::isInstance)
                        .filter(address -> !address.isLoopbackAddress())
                        .filter(address -> !address.isLinkLocalAddress())
                        .map(InetAddress::getHostAddress))
                .distinct()
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));

        // Always last, always there: it is what to use when everybody is at the same keyboard.
        addresses.add("127.0.0.1");
        return addresses;
    }

    private static boolean usable(NetworkInterface network) {
        try {
            return network.isUp() && !network.isLoopback() && !network.isVirtual();
        } catch (SocketException e) {
            return false;
        }
    }

    /** Lower sorts first: a real network card above a tunnel, a tunnel above anything unknown. */
    private static int rank(NetworkInterface network) {
        String name = network.getName().toLowerCase(Locale.ROOT);
        if (VIRTUAL.stream().anyMatch(name::startsWith)) {
            return 2;
        }
        return REAL.stream().anyMatch(name::startsWith) ? 0 : 1;
    }
}
