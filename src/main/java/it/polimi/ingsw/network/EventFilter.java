package it.polimi.ingsw.network;

import java.io.ObjectInputFilter;

/**
 * What a peer is allowed to send us, whichever way it is connected.
 * <p>
 * readObject builds the whole object graph before anything checks its type, so any class on
 * the classpath — jackson, javafx, jline — was reachable from the wire. The filter runs
 * during deserialization instead: the game's own types and the handful of JDK ones they are
 * made of, and nothing else.
 */
public final class EventFilter {
    public static final ObjectInputFilter INSTANCE = ObjectInputFilter.Config.createFilter(
            "it.polimi.ingsw.**;"
                    + "org.javatuples.**;"
                    + "java.lang.*;java.lang.reflect.*;java.util.*;java.time.*;java.math.*;"
                    + "!*");

    private EventFilter() {
    }
}
