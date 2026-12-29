package it.polimi.ingsw.view.gui.sound;

import it.polimi.ingsw.utils.Logger;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.media.AudioClip;

import java.net.URL;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.prefs.Preferences;

/**
 * Plays the game's sound effects.
 * <p>
 * Effects are short, so they are {@link AudioClip}s rather than a media player: several can sound at
 * once, which matters when a volley of meteors lands.
 * <p>
 * Whether sound is on, and how loud, is remembered between sittings. A missing or unplayable file
 * is logged once and then ignored — a game should not stop because a sound will not play.
 *
 * @author Daniele Toniolo
 */
public final class Sounds {
    /** What makes the noise. The film of the animations puts a recorder in the place of the real one. */
    public interface Speaker {
        /**
         * @param path    which file, on the classpath
         * @param volume  how loud, from 0 to 1
         * @param balance from which side, from -1 on the left to 1 on the right
         */
        void play(String path, double volume, double balance);
    }

    private static final Preferences PREFS = Preferences.userNodeForPackage(Sounds.class);
    private static final String ENABLED_KEY = "sound.enabled";
    private static final String VOLUME_KEY = "sound.volume";

    /** How far to one side something at the edge of the window is heard: all the way is only one ear. */
    private static final double WIDEST = 0.7;

    private static final Map<String, AudioClip> CLIPS = new HashMap<>();
    private static final Map<Sound, Integer> TURNS = new EnumMap<>(Sound.class);

    /** Read from the interface thread, written from the options panel, and read again from
     *  whichever dispatch thread delivers the event that makes the noise. */
    private static volatile boolean enabled = PREFS.getBoolean(ENABLED_KEY, true);
    private static volatile double volume = PREFS.getDouble(VOLUME_KEY, 0.7);
    private static volatile Speaker speaker = Sounds::aloud;

    /** Set once it turns out that there is nothing here to play them on. */
    private static volatile boolean unavailable;

    private Sounds() {
    }

    /**
     * Gets everything ready. The first clip a program plays starts a fifth of a second late, while the
     * system wakes up: so that one is played here, with nobody to hear it.
     */
    public static void prepare() {
        doWithout();
        Thread.ofVirtual().name("sounds").start(() -> {
            for (Sound sound : Sound.values()) {
                sound.paths().forEach(Sounds::clip);
            }
            aloud(Sound.BUTTON.paths().getFirst(), 0, 0);
        });
    }

    /**
     * On a machine with nothing to play a clip on, JavaFX finds out in a thread of its own, long after
     * whoever asked has gone: the only place left to hear of it is where every thread ends up. What is
     * not about sound goes on as it did.
     */
    static void doWithout() {
        Thread.UncaughtExceptionHandler others = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, e) -> {
            if (Arrays.stream(e.getStackTrace()).anyMatch(at -> at.getClassName().startsWith("com.sun.media.jfxmedia"))) {
                unavailable = true;
                Logger.getInstance().logWarning("Effects cannot play here: " + e, false);
            } else if (others != null) {
                others.uncaughtException(thread, e);
            } else {
                System.err.print("Exception in thread \"" + thread.getName() + "\" ");
                e.printStackTrace();
            }
        });
    }

    static boolean isUnavailable() {
        return unavailable;
    }

    /**
     * Plays an effect, if sound is on.
     *
     * @param sound what to play
     */
    public static void play(Sound sound) {
        play(sound, 0);
    }

    /**
     * Plays an effect from where it is seen to happen.
     *
     * @param sound what to play
     * @param node  anything on the same screen
     * @param at    where, in the scene
     */
    public static void play(Sound sound, Node node, Point2D at) {
        double wide = node.getScene() == null ? 0 : node.getScene().getWidth();
        play(sound, wide <= 0 ? 0 : side(at.getX() / wide));
    }

    /** From which side something is heard, for how far across the window it is. */
    static double side(double across) {
        return WIDEST * Math.clamp(2 * across - 1, -1, 1);
    }

    private static void play(Sound sound, double balance) {
        if (enabled && volume > 0) {
            speaker.play(next(sound), volume, balance);
            switch (sound) {
                case HIT, ROCK_BROKEN -> Music.makeRoom(0.4, 0.3);
                // These two are music themselves, and in a key of their own.
                case HORN, REWARD -> Music.makeRoom(0, 1.4);
                default -> {
                }
            }
        }
    }

    /** The ones made more than once take turns, so the same one is never heard twice in a row. */
    static synchronized String next(Sound sound) {
        int turn = TURNS.merge(sound, 1, Integer::sum);
        return sound.paths().get(turn % sound.paths().size());
    }

    private static void aloud(String path, double volume, double balance) {
        AudioClip clip = unavailable ? null : clip(path);
        if (clip != null) {
            clip.play(volume, balance, 1, 0, 0);
        }
    }

    /** @param other what makes the noise from now on */
    public static void through(Speaker other) {
        speaker = other;
    }

    /**
     * @return true when the game is allowed to make a noise
     */
    public static boolean isEnabled() {
        return enabled;
    }

    /**
     * @param on whether the game may make a noise
     */
    public static void setEnabled(boolean on) {
        enabled = on;
        PREFS.putBoolean(ENABLED_KEY, on);
    }

    /**
     * @return how loud, from 0 to 1
     */
    public static double getVolume() {
        return volume;
    }

    /**
     * @param level how loud, from 0 to 1
     */
    public static void setVolume(double level) {
        volume = Math.clamp(level, 0, 1);
        PREFS.putDouble(VOLUME_KEY, volume);
    }

    /**
     * A clip is decoded once and kept. An effect that cannot be loaded is remembered as absent,
     * so it is complained about once rather than on every hit — which is why this cannot be a
     * {@code computeIfAbsent}: that does not store a null, and would retry forever.
     */
    private static synchronized AudioClip clip(String path) {
        if (CLIPS.containsKey(path)) {
            return CLIPS.get(path);
        }
        AudioClip clip = null;
        URL url = Sounds.class.getResource(path);
        if (url == null) {
            Logger.getInstance().logWarning("No such sound: " + path, false);
        } else {
            try {
                clip = new AudioClip(url.toExternalForm());
            } catch (Exception | LinkageError e) {
                // Without the system's sound libraries the first call says so in one way and every
                // later one in another: they are both this, and neither may reach a button.
                Logger.getInstance().logWarning("Could not load " + path + ": " + e, false);
            }
        }
        CLIPS.put(path, clip);
        return clip;
    }
}
