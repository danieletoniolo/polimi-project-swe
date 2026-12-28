package it.polimi.ingsw.network.p2p;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.time.Duration;
import java.util.Arrays;

/**
 * The way between two machines that turned out to work.
 *
 * @param route     what kind of way it is
 * @param roundTrip how long there and back takes
 */
public record Path(Route route, Duration roundTrip) {
    public enum Route {
        /** The same house, or a private network the two share. */
        LOCAL,
        /** The internet, each machine with an address of its own. */
        IPV6,
        /** The internet, through the hole each router has opened for its own side. */
        IPV4
    }

    /**
     * @param here  the address on this side
     * @param there the address on the other, as this side sees it. Null if it is not known, because
     *              no code had it: a router on the way has called from a place of its own choosing
     */
    static Route route(InetAddress here, InetAddress there) {
        if (there == null) {
            return here instanceof Inet6Address ? Route.IPV6 : Route.IPV4;
        }
        byte[] address = there.getAddress();
        if (there instanceof Inet6Address) {
            // Two machines on one network have the same first half; unique local ones start with fc or fd.
            boolean together = here instanceof Inet6Address
                    && Arrays.equals(Arrays.copyOf(here.getAddress(), 8), Arrays.copyOf(address, 8));
            return together || (address[0] & 0xFE) == 0xFC || there.isLinkLocalAddress() || there.isLoopbackAddress()
                    ? Route.LOCAL : Route.IPV6;
        }
        // 100.64.0.0/10 is what a virtual private network hands out, and what a provider keeps to itself.
        boolean shared = (address[0] & 0xFF) == 100 && (address[1] & 0xC0) == 64;
        return shared || there.isSiteLocalAddress() || there.isLinkLocalAddress() || there.isLoopbackAddress()
                ? Route.LOCAL : Route.IPV4;
    }
}
