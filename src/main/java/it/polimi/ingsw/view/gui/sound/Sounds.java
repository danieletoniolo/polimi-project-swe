package it.polimi.ingsw.view.gui.sound;

import it.polimi.ingsw.utils.Logger;
import javafx.scene.media.AudioClip;

import java.net.URL;
import java.util.EnumMap;
import java.util.Map;
import java.util.prefs.Preferences;

/**
 * Plays the game's sound effects.
 * <p>
 * The game had no audio at all. Effects are short, so they are {@link AudioClip}s rather than a
 * media player: several can sound at once, which matters when a volley of meteors lands.
 * <p>
 * Whether sound is on, and how loud, is remembered between sittings. A missing or unplayable file
 * is logged once and then ignored — a game should not stop because a sound will not play.
 *
 * @author Daniele Toniolo
 */
public final class Sounds {
    private static final Preferences PREFS = Preferences.userNodeForPackage(Sounds.class);
    private static final String ENABLED_KEY = "sound.enabled";
    private static final String VOLUME_KEY = "sound.volume";

    private static final Map<Sound, AudioClip> CLIPS = new EnumMap<>(Sound.class);

    /** Read from the interface thread, written from the options panel, and read again from
     *  whichever dispatch thread delivers the event that makes the noise. */
    private static volatile boolean enabled = PREFS.getBoolean(ENABLED_KEY, true);
    private static volatile double volume = PREFS.getDouble(VOLUME_KEY, 0.7);

    private Sounds() {
    }

    /**
     * Plays an effect, if sound is on.
     *
     * @param sound what to play
     */
    public static void play(Sound sound) {
        if (!enabled || volume <= 0) {
            return;
        }
        AudioClip clip = clip(sound);
        if (clip != null) {
            clip.play(volume);
        }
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
    private static synchronized AudioClip clip(Sound sound) {
        if (CLIPS.containsKey(sound)) {
            return CLIPS.get(sound);
        }
        AudioClip clip = null;
        URL url = Sounds.class.getResource(sound.path());
        if (url == null) {
            Logger.getInstance().logWarning("No such sound: " + sound.path(), false);
        } else {
            try {
                clip = new AudioClip(url.toExternalForm());
            } catch (Exception e) {
                Logger.getInstance().logWarning("Could not load " + sound.path() + ": " + e, false);
            }
        }
        CLIPS.put(sound, clip);
        return clip;
    }
}
