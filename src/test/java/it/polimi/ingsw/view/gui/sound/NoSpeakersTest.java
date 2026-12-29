package it.polimi.ingsw.view.gui.sound;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A machine with nothing to play a sound on, as JavaFX lets the game know of it. */
class NoSpeakersTest {
    private final List<Throwable> loud = new CopyOnWriteArrayList<>();
    private Thread.UncaughtExceptionHandler before;

    @BeforeEach
    void listen() {
        before = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((_, e) -> loud.add(e));
        Sounds.doWithout();
    }

    @AfterEach
    void stopListening() {
        Thread.setDefaultUncaughtExceptionHandler(before);
    }

    private static void inAThread(RuntimeException thrown) throws InterruptedException {
        Thread thread = new Thread(() -> {
            throw thrown;
        });
        thread.start();
        thread.join();
    }

    @Test
    @DisplayName("The game does without the effects, and does not make a fuss about it")
    void itDoesWithout() throws InterruptedException {
        // Its class is not ours to name: what tells it apart is where it comes from.
        RuntimeException silence = new RuntimeException("Could not create player!");
        silence.setStackTrace(new StackTraceElement[]{
                new StackTraceElement("com.sun.media.jfxmediaimpl.NativeMediaManager", "getPlayer", null, -1),
                new StackTraceElement("java.lang.Thread", "run", null, -1)});
        inAThread(silence);
        assertTrue(Sounds.isUnavailable());
        assertTrue(loud.isEmpty(), "it was reported as a fault of the game: " + loud);
    }

    @Test
    @DisplayName("Anything else is as loud as before")
    void theRestIsStillHeard() throws InterruptedException {
        RuntimeException fault = new IllegalStateException("a fault");
        inAThread(fault);
        assertEquals(List.of(fault), loud);
    }
}
