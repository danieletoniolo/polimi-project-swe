package it.polimi.ingsw.network.p2p;

import it.polimi.ingsw.utils.Logger;

import java.io.IOException;
import java.net.InetAddress;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.prefs.Preferences;

/**
 * The ports a router has opened for good, written down until they are closed.
 * <p>
 * Nearly every port has a time, and a game that crashes is cleaned up after by the router. Some
 * routers know no time: those stay open until somebody says otherwise, so the next run does.
 */
final class LeftOpen {
    private static final String KEY = "routerPorts";

    /** Preferences hold 8 KB a value. Past this many, the oldest is not worth keeping. */
    private static final int MOST = 16;

    private final Preferences notes;

    LeftOpen(Preferences notes) {
        this.notes = notes;
    }

    synchronized void add(Upnp router, int port) {
        List<String> lines = lines();
        String line = line(router, port);
        if (!lines.contains(line)) {
            lines.add(line);
            write(lines.subList(Math.max(0, lines.size() - MOST), lines.size()));
        }
    }

    synchronized void remove(Upnp router, int port) {
        remove(line(router, port)::equals);
    }

    /** Closes what other runs of the game have left behind, if they are over and it is still there. */
    void closeAll() {
        List<String> found;
        synchronized (this) {
            found = lines();
        }
        for (String line : found) {
            String[] parts = line.split(" ");
            try {
                if (isRunning(Long.parseLong(parts[0]), Long.parseLong(parts[1]))) {
                    continue;
                }
                Upnp router = new Upnp(URI.create(parts[2]), parts[3], InetAddress.ofLiteral(parts[4]), this);
                int port = Integer.parseInt(parts[5]);
                if (router.isOurs(port)) {
                    router.close(0, port);
                }
                forget(line);
            } catch (IOException e) {
                // Another network, today. It is kept for when this machine is back on that one.
                Logger.getInstance().logInfo("A router with a port left open does not answer: " + e.getMessage(), false);
            } catch (RuntimeException e) {
                // Not something this version writes.
                forget(line);
            }
        }
    }

    private synchronized void forget(String line) {
        remove(line::equals);
    }

    private void remove(Predicate<String> which) {
        List<String> lines = lines();
        if (lines.removeIf(which)) {
            write(lines);
        }
    }

    private List<String> lines() {
        List<String> lines = new ArrayList<>(notes.get(KEY, "").lines().toList());
        lines.removeIf(String::isBlank);
        return lines;
    }

    private void write(List<String> lines) {
        if (lines.isEmpty()) {
            notes.remove(KEY);
        } else {
            notes.put(KEY, String.join("\n", lines));
        }
        try {
            // Now, and not when the program ends: this is for when it does not end well.
            notes.flush();
        } catch (java.util.prefs.BackingStoreException e) {
            Logger.getInstance().logWarning("Could not write down a port left open: " + e, false);
        }
    }

    /** With who opened it: two games on one machine must not close each other's. */
    private static String line(Upnp router, int port) {
        ProcessHandle me = ProcessHandle.current();
        return String.join(" ", String.valueOf(me.pid()), String.valueOf(started(me)), router.control().toString(), router.service(),
                router.self().getHostAddress(), String.valueOf(port));
    }

    private static boolean isRunning(long process, long started) {
        return ProcessHandle.of(process).filter(one -> started(one) == started).isPresent();
    }

    private static long started(ProcessHandle process) {
        return process.info().startInstant().map(java.time.Instant::toEpochMilli).orElse(0L);
    }
}
