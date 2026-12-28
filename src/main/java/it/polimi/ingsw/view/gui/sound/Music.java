package it.polimi.ingsw.view.gui.sound;

import it.polimi.ingsw.utils.Logger;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

import java.net.URL;
import java.util.prefs.Preferences;

/**
 * The music under the game: one loop for the menus, one for building the ship, one for flying it.
 * <p>
 * Effects are short and fired and forgotten, so they are {@code AudioClip}s. Music is long, loops,
 * and has to fade from one piece into the next when the screen changes, which a clip cannot do
 * once it is playing; a {@link MediaPlayer} can. It has its own switch and its own volume, apart
 * from the effects': plenty of players want the one without the other.
 * <p>
 * The three are one tune played three ways, by {@code tools/sounds/Music.java}. They are WAVs because the
 * player takes half a second to start a compressed file over, which is heard. Everything here runs on
 * the JavaFX thread, except for {@link #makeRoom}, which can be asked for from any.
 *
 * @author Daniele Toniolo
 */
public final class Music {
    /** The three pieces, each a loop that wraps without a seam. */
    public enum Track {
        MENU("/music/menu.wav"),
        BUILDING("/music/building.wav"),
        FLIGHT("/music/flight.wav");

        private final String path;

        Track(String path) {
            this.path = path;
        }

        /** @return where it lives on the classpath */
        String path() {
            return path;
        }
    }

    private static final Preferences PREFS = Preferences.userNodeForPackage(Music.class);
    private static final String ENABLED_KEY = "music.enabled";
    private static final String VOLUME_KEY = "music.volume";

    /** Long enough to be a fade, short enough that the new screen's music is there when it is. */
    private static final Duration FADE = Duration.millis(1200);

    /** How quickly it steps aside. */
    private static final Duration ASIDE = Duration.millis(60);

    private static boolean enabled = PREFS.getBoolean(ENABLED_KEY, true);
    private static final DoubleProperty volume = new SimpleDoubleProperty(PREFS.getDouble(VOLUME_KEY, 0.5));

    /** How much of that is left while something else is being heard: all of it, most of the time. */
    private static final DoubleProperty room = new SimpleDoubleProperty(1);
    private static Timeline making;

    /** What the screen on show asks for, playing or not. */
    private static Track wanted;
    private static Track playing;
    private static MediaPlayer player;

    /** How far the piece that is playing has been faded in. */
    private static DoubleProperty shown;

    /** Set once media turns out not to play here at all, so it is not tried on every screen. */
    private static boolean unavailable;

    private Music() {
    }

    /**
     * Asks for a piece. Asking for the one already playing changes nothing, so screens that share
     * a piece pass it along without starting it over.
     *
     * @param track the piece this screen goes with
     */
    public static void play(Track track) {
        wanted = track;
        if (enabled && track != playing) {
            start(track);
        }
    }

    public static boolean isEnabled() {
        return enabled;
    }

    /** Turns the music off, fading, or back on with the piece the current screen asked for. */
    public static void setEnabled(boolean on) {
        enabled = on;
        PREFS.putBoolean(ENABLED_KEY, on);
        if (on && wanted != null && playing == null) {
            start(wanted);
        } else if (!on) {
            stop();
        }
    }

    public static double getVolume() {
        return volume.get();
    }

    public static void setVolume(double level) {
        volume.set(Math.clamp(level, 0, 1));
        PREFS.putDouble(VOLUME_KEY, volume.get());
    }

    /**
     * Steps back for something that has to be heard, and comes in again after it.
     *
     * @param share   how much of the music is left meanwhile, from nothing to one
     * @param seconds for how long
     */
    static void makeRoom(double share, double seconds) {
        Platform.runLater(() -> {
            if (making != null) {
                making.stop();
            }
            making = new Timeline(
                    new KeyFrame(ASIDE, new KeyValue(room, share)),
                    new KeyFrame(ASIDE.add(Duration.seconds(seconds)), new KeyValue(room, share)),
                    new KeyFrame(ASIDE.add(Duration.seconds(seconds)).add(FADE), new KeyValue(room, 1, Interpolator.EASE_BOTH)));
            making.play();
        });
    }

    private static void start(Track track) {
        if (unavailable) {
            return;
        }
        URL url = Music.class.getResource(track.path);
        if (url == null) {
            Logger.getInstance().logWarning("No such music: " + track.path, false);
            return;
        }
        MediaPlayer next;
        try {
            next = new MediaPlayer(new Media(url.toExternalForm()));
        } catch (RuntimeException | UnsatisfiedLinkError e) {
            // Some systems have no media support at all; the game is still a game without music.
            unavailable = true;
            Logger.getInstance().logWarning("Music cannot play here: " + e, false);
            return;
        }
        next.setOnError(() -> Logger.getInstance().logWarning("Music stopped: " + next.getError(), false));
        next.setCycleCount(MediaPlayer.INDEFINITE);
        DoubleProperty in = new SimpleDoubleProperty(0);
        next.volumeProperty().bind(in.multiply(volume).multiply(room));
        next.play();
        fade(in, 1);

        stop();
        player = next;
        shown = in;
        playing = track;
    }

    /** Fades the current piece out and lets it go. */
    private static void stop() {
        if (player != null) {
            MediaPlayer old = player;
            fade(shown, 0).setOnFinished(_ -> {
                old.volumeProperty().unbind();
                old.dispose();
            });
        }
        player = null;
        playing = null;
    }

    private static Timeline fade(DoubleProperty shown, double to) {
        Timeline fade = new Timeline(new KeyFrame(FADE, new KeyValue(shown, to)));
        fade.play();
        return fade;
    }
}
