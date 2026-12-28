package it.polimi.ingsw.view.gui.sound;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.BufferedInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** One of the effects, to be measured: nobody listens to them in a test. */
public record Wave(double[] samples, double rate) {
    /** How long a moment is when looking for the loudest, in seconds. */
    private static final double MOMENT = 0.1;

    public static Wave read(String path) {
        try (AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(Wave.class.getResourceAsStream(path)))) {
            AudioFormat format = in.getFormat();
            assertEquals(1, format.getChannels(), path);
            assertEquals(16, format.getSampleSizeInBits(), path);
            ByteBuffer bytes = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
            double[] samples = new double[bytes.remaining() / 2];
            for (int i = 0; i < samples.length; i++) {
                samples[i] = bytes.getShort() / 32768.0;
            }
            return new Wave(samples, format.getSampleRate());
        } catch (Exception e) {
            throw new AssertionError(path + " cannot be played", e);
        }
    }

    public double seconds() {
        return samples.length / rate;
    }

    public double peak(double from, double to) {
        double most = 0;
        for (int i = Math.max(0, (int) (from * rate)); i < Math.min(samples.length, to * rate); i++) {
            most = Math.max(most, Math.abs(samples[i]));
        }
        return most;
    }

    /** How loud it is in its loudest moment. */
    public double loudest() {
        return loud(whenLoudest());
    }

    /** When that is: the middle of it, in seconds. */
    public double whenLoudest() {
        double best = 0;
        for (double at = 0; at < seconds(); at += 0.01) {
            best = loud(at) > loud(best) ? at : best;
        }
        return best;
    }

    private double loud(double middle) {
        double sum = 0;
        for (int i = Math.max(0, (int) ((middle - MOMENT / 2) * rate)); i < Math.min(samples.length, (middle + MOMENT / 2) * rate); i++) {
            sum += samples[i] * samples[i];
        }
        return Math.sqrt(sum / (MOMENT * rate));
    }
}
