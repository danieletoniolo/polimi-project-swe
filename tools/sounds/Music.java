import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.DoubleUnaryOperator;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

/**
 * Plays the music of the game, and writes it down: one tune, three ways of playing it.
 *
 *   java tools/sounds/Music.java src/main/resources/music [menu|building|flight ...]
 *
 * It is country and blues, because they are truckers, and it is about the sky, because of where they
 * drive. The tune is in E minor. In flight it is played on a bent electric guitar over a train beat; in
 * the menu slowly, with a pedal steel; and while the ship is built the same notes lie over G major, where
 * they are cheerful, among a banjo and somebody hitting a plate with a wrench.
 *
 * Nothing is recorded. A string is a burst of noise going round a loop as long as its note, losing a
 * little of itself each time; the drums are noise and falling tones; the pedal steel is one voice that
 * slides. What cannot be heard from here is measured: how loud each instrument is for an ear is brought to
 * the number written next to it, which is what the balance between them is.
 *
 * Every piece goes round without a seam: what still rings after the last bar rings over the first. They
 * are WAVs for that: the game's player takes half a second to start a compressed file over. Only
 * StrictMath is used, whose results are the same on every machine.
 */
public class Music {
    /** What everything is worked out at, and what is written: under it there is nothing above 16 kHz to lose. */
    private static final int RATE = 44100;
    private static final int WRITTEN = 32000;

    /** How much softer than full it is written: it is there to be played over. */
    private static final double UNDER = decibels(-6.5);

    private static final double TURN = 2 * Math.PI;

    private static double hertz(double note) {
        return 440 * StrictMath.pow(2, (note - 69) / 12);
    }

    private static double decibels(double much) {
        return StrictMath.pow(10, much / 20);
    }

    private static double ease(double t) {
        return t * t * (3 - 2 * t);
    }

    // Filters ------------------------------------------------------------------------------------

    private static double[] each(double[] in, DoubleUnaryOperator change) {
        double[] out = new double[in.length];
        for (int i = 0; i < in.length; i++) {
            out[i] = change.applyAsDouble(in[i]);
        }
        return out;
    }

    private static double[] low(double[] in, double pitch) {
        double share = 1 - StrictMath.exp(-TURN * pitch / RATE), held = 0;
        double[] out = new double[in.length];
        for (int i = 0; i < in.length; i++) {
            held += share * (in[i] - held);
            out[i] = held;
        }
        return out;
    }

    private static double[] high(double[] in, double pitch) {
        double[] under = low(in, pitch), out = new double[in.length];
        for (int i = 0; i < in.length; i++) {
            out[i] = in[i] - under[i];
        }
        return out;
    }

    /** Lifts what is around a pitch, or lowers it. */
    private static double[] bell(double[] in, double pitch, double narrow, double much) {
        double lift = StrictMath.pow(10, much / 40), w = TURN * pitch / RATE, side = StrictMath.sin(w) / (2 * narrow), c = StrictMath.cos(w);
        double all = 1 + side / lift;
        double b0 = (1 + side * lift) / all, b1 = -2 * c / all, b2 = (1 - side * lift) / all, a2 = (1 - side / lift) / all;
        double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
        double[] out = new double[in.length];
        for (int i = 0; i < in.length; i++) {
            double y = b0 * in[i] + b1 * x1 + b2 * x2 - b1 * y1 - a2 * y2;
            x2 = x1;
            x1 = in[i];
            y2 = y1;
            y1 = y;
            out[i] = y;
        }
        return out;
    }

    // Strings ------------------------------------------------------------------------------------

    /**
     * How a string is played.
     *
     * @param from  how many semitones away it is bent from, and `bend` in how many seconds
     * @param shake how far the finger shakes it once it has settled
     * @param ring  how long it would ring if it were let
     * @param dull  how much of its brightness it loses each time round
     * @param pick  where along it it is struck: near the end it is thin, further in it is round
     */
    private record Touch(double from, double bend, double shake, double ring, double dull, double pick) {
        Touch(double ring, double dull, double pick) {
            this(0, 0, 0, ring, dull, pick);
        }
    }

    private static final Touch PLAIN = new Touch(3.2, 0.10, 0.12);
    private static final Touch LONG = new Touch(-1, 0.10, 0.18, 4.5, 0.09, 0.12);
    private static final Touch SLUR = new Touch(-2, 0.09, 0.10, 4.0, 0.09, 0.12);
    private static final Touch LOW = new Touch(2.6, 0.16, 0.14);
    private static final Touch PALM = new Touch(0.32, 0.42, 0.18);
    private static final Touch CHOP = new Touch(0.22, 0.25, 0.10);
    private static final Touch BASS = new Touch(1.6, 0.55, 0.30);
    private static final Touch OPEN = new Touch(2.8, 0.14, 0.2);
    private static final Touch BANJO = new Touch(0.85, 0.05, 0.07);

    private static double[] string(double note, double seconds, double hard, Touch touch, Random random) {
        double[] out = new double[(int) ((seconds + 0.12) * RATE)];
        double period = RATE / hertz(note);

        // The pick: as long as one turn, softer when it is softer, and with nothing standing still in it.
        int burst = Math.min((int) Math.ceil(period), out.length);
        double[] pick = new double[out.length];
        double soft = 0, mean = 0;
        for (int i = 0; i < burst; i++) {
            soft += (0.35 + 0.6 * hard) * (random.nextDouble() * 2 - 1 - soft);
            pick[i] = soft;
            mean += soft / Math.ceil(period);
        }
        for (int i = 0; i < burst; i++) {
            pick[i] -= mean;
        }

        int struck = Math.max(1, (int) (touch.pick * period));
        double[] loop = new double[(int) (RATE / hertz(note + Math.min(0, touch.from) - 1)) + 8], turning = new double[out.length];
        double last = 0;
        for (int i = 0, at = 0; i < out.length; i++, at = (at + 1) % loop.length) {
            double now = (double) i / RATE;
            double turn = period;
            if (touch.from != 0 || touch.shake != 0) {
                double bent = touch.from == 0 ? 0 : touch.from * (1 - ease(Math.min(1, now / touch.bend)));
                double shaken = touch.shake * Math.min(1, Math.max(0, (now - 0.28) / 0.35)) * StrictMath.sin(TURN * 5.4 * now);
                turn = RATE / hertz(note + bent + shaken);
            }
            double kept = StrictMath.pow(0.001, turn / RATE / (now > seconds ? 0.07 : touch.ring));
            double back = turn - touch.dull; // losing brightness takes that long, and would leave it flat
            double dulled = (1 - touch.dull) * between(loop, at, back) + touch.dull * last;
            last = between(loop, at, back);
            turning[i] = pick[i] - (i >= struck ? 0.70 * pick[i - struck] : 0) + kept * dulled;
            loop[at] = turning[i];
        }

        int pickup = (int) (0.31 * period / 2);
        for (int i = 0; i < out.length; i++) {
            out[i] = (turning[i] - (i >= pickup ? 0.35 * turning[i - pickup] : 0)) * (0.35 + 0.65 * hard) * Math.min(1, (out.length - i) / 300.0);
        }
        return out;
    }

    /** What went past that long ago, which is hardly ever a whole number of samples: from the four around it. */
    private static double between(double[] loop, int at, double back) {
        int whole = (int) back - 1;
        double f = back - whole;
        return -(f - 1) * (f - 2) * (f - 3) / 6 * loop[Math.floorMod(at - whole, loop.length)]
                + f * (f - 2) * (f - 3) / 2 * loop[Math.floorMod(at - whole - 1, loop.length)]
                - f * (f - 1) * (f - 3) / 2 * loop[Math.floorMod(at - whole - 2, loop.length)]
                + f * (f - 1) * (f - 2) / 6 * loop[Math.floorMod(at - whole - 3, loop.length)];
    }

    // Things that are struck ---------------------------------------------------------------------

    private static double[] noise(double seconds, Random random) {
        double[] out = new double[(int) (seconds * RATE)];
        for (int i = 0; i < out.length; i++) {
            out[i] = random.nextDouble() * 2 - 1;
        }
        return out;
    }

    private static double[] fade(double[] in, double attack, double fall) {
        double[] out = new double[in.length];
        for (int i = 0; i < in.length; i++) {
            double now = (double) i / RATE;
            out[i] = in[i] * Math.min(1, now / attack) * StrictMath.exp(-now / fall) * Math.min(1, (in.length - i) / 200.0);
        }
        return out;
    }

    private static double[] kick() {
        double[] out = new double[(int) (0.3 * RATE)];
        double turned = 0;
        for (int i = 0; i < out.length; i++) {
            double now = (double) i / RATE;
            turned += TURN * (52 + 85 * StrictMath.exp(-now * 38)) / RATE;
            out[i] = StrictMath.sin(turned) * StrictMath.exp(-now * 13) * Math.min(1, now / 0.002)
                    + 0.25 * StrictMath.sin(TURN * 1100 * now) * StrictMath.exp(-now * 260);
        }
        return out;
    }

    /** A brush on the snare: it lands softly, and the skin only answers when it lands hard. */
    private static double[] brush(double hard, Random random) {
        double[] out = fade(bell(high(low(noise(0.22, random), 6200), 1100), 3200, 0.8, 4), 0.004 + 0.006 * (1 - hard), 0.022 + 0.045 * hard);
        for (int i = 0; i < out.length; i++) {
            double now = (double) i / RATE;
            out[i] = out[i] * hard + 0.55 * hard * hard * StrictMath.sin(TURN * 196 * now) * StrictMath.exp(-now * 32) * Math.min(1, now / 0.003);
        }
        return out;
    }

    private static double[] shaker(double hard, Random random) {
        return each(fade(high(noise(0.09, random), 5200), 0.012, 0.02), v -> v * hard);
    }

    private static double[] cymbal(Random random) {
        double[] out = noise(2.6, random);
        for (int i = 0; i < out.length; i++) {
            double metal = 0, now = (double) i / RATE;
            for (double pitch : new double[]{3170, 4230, 5410, 6130, 7920, 9310}) {
                metal += Math.signum(StrictMath.sin(TURN * pitch * now));
            }
            out[i] = out[i] * 0.7 + metal * 0.07;
        }
        return fade(high(out, 4200), 0.006, 0.7);
    }

    /** A few people clapping, none of them quite together. */
    private static double[] clap(Random random) {
        double[] out = new double[(int) (0.2 * RATE)];
        for (int hands = 0; hands < 4; hands++) {
            double[] one = fade(bell(high(low(noise(0.16, random), 5000), 700), 1300, 1.2, 8), 0.001, hands == 3 ? 0.045 : 0.008);
            int late = (int) ((hands * 0.010 + random.nextDouble() * 0.003) * RATE);
            for (int i = 0; i < one.length && i + late < out.length; i++) {
                out[i + late] += one[i];
            }
        }
        return out;
    }

    /** A wrench on a sheet of hull, as in the effects: it rings at pitches that have nothing to do with each other. */
    private static double[] wrench(double pitch, Random random) {
        double[] out = new double[(int) (0.7 * RATE)];
        double[] rings = {1, 1.58, 2.24, 2.92, 3.46, 4.47};
        for (int k = 0; k < rings.length; k++) {
            double at = pitch * rings[k] * (0.99 + 0.02 * random.nextDouble()), fall = 0.13 / StrictMath.pow(rings[k], 0.6), loud = 1 / (1 + 0.35 * k);
            for (int i = 0; i < out.length; i++) {
                double now = (double) i / RATE;
                out[i] += loud * StrictMath.sin(TURN * at * now) * StrictMath.exp(-now / fall);
            }
        }
        return out;
    }

    // What the sound goes through ----------------------------------------------------------------

    private static double[] echo(double[] in, double seconds, double again, double wet) {
        int late = (int) (seconds * RATE);
        double[] heard = in.clone(), out = in.clone();
        double dull = 0;
        for (int i = late; i < in.length; i++) {
            dull += 0.45 * (heard[i - late] - dull);
            heard[i] += dull * again;
            out[i] += heard[i - late] * wet;
        }
        return out;
    }

    private static double[] tremolo(double[] in, double fast, double deep) {
        double[] out = new double[in.length];
        for (int i = 0; i < in.length; i++) {
            out[i] = in[i] * (1 - deep * (0.5 + 0.5 * StrictMath.sin(TURN * fast * (i - Track.BEFORE) / RATE)));
        }
        return out;
    }

    /** A guitar amplifier: pushed, it folds the top of the wave over, a little more on one side. */
    private static double[] amplifier(double[] in, double push, double top) {
        double most = 0;
        for (double v : in) {
            most = Math.max(most, Math.abs(v));
        }
        double much = push / most, rest = StrictMath.tanh(0.12);
        double[] pushed = each(high(in, 90), v -> StrictMath.tanh(v * much + 0.12) - rest);
        return low(low(bell(bell(pushed, 2400, 0.8, 3.5), 230, 0.7, 2), top), top * 1.4);
    }

    private static double[][] reverb(double[] in, double size, double tail) {
        int[] walls = {1557, 1617, 1491, 1422, 1277, 1356, 1188, 1116}, corners = {225, 556, 441, 341};
        double[][] out = new double[2][];
        IntStream.range(0, 2).parallel().forEach(side -> {
            double[] sum = new double[in.length];
            for (int wall : walls) {
                int late = (int) (wall * size) + side * 23;
                double back = StrictMath.pow(0.001, late / (double) RATE / tail), dull = 0;
                double[] held = new double[late];
                for (int i = 0, k = 0; i < in.length; i++, k = k + 1 == late ? 0 : k + 1) {
                    double old = held[k];
                    dull += 0.6 * (old - dull);
                    held[k] = in[i] + dull * back;
                    sum[i] += old / 8;
                }
            }
            for (int corner : corners) {
                int late = corner + side * 23;
                double[] held = new double[late];
                for (int i = 0, k = 0; i < in.length; i++, k = k + 1 == late ? 0 : k + 1) {
                    double old = held[k], v = sum[i] + old * 0.5;
                    held[k] = v;
                    sum[i] = old - v * 0.5;
                }
            }
            out[side] = sum;
        });
        return out;
    }

    /** How loud something is while it plays, for an ear: with less of the bass, and a little more of the top. */
    private static double heard(double[] in) {
        double[] ear = bell(high(high(in, 110), 60), 3500, 0.5, 4);
        int moment = (int) (0.4 * RATE);
        List<Double> moments = new ArrayList<>();
        for (int from = 0; from + moment < ear.length; from += moment) {
            double sum = 0;
            for (int i = from; i < from + moment; i++) {
                sum += ear[i] * ear[i];
            }
            moments.add(sum / moment);
        }
        double most = Collections.max(moments), sum = 0;
        int many = 0;
        for (double v : moments) {
            if (v > most / 100) {
                sum += v;
                many++;
            }
        }
        return 10 * StrictMath.log10(sum / many);
    }

    // The tune -----------------------------------------------------------------------------------

    private enum Chord {
        Em(40, 52, 55, 59, 64), Am(45, 52, 57, 60, 64), C(36, 52, 55, 60, 64), B7(35, 51, 57, 59, 63), G(43, 50, 55, 59, 62), D(38, 50, 54, 57, 62);

        final int root;
        final int[] tones;

        Chord(int root, int... tones) {
            this.root = root;
            this.tones = tones;
        }

        /** Where the bass finds it. */
        int deep() {
            return root >= 40 ? root - 12 : root;
        }
    }

    private static final List<Chord> BLUES = List.of(Chord.Em, Chord.Em, Chord.Em, Chord.Em, Chord.Am, Chord.Am, Chord.Em, Chord.Em, Chord.C, Chord.B7, Chord.Em, Chord.B7);
    private static final List<Chord> OPEN_ROAD = List.of(Chord.C, Chord.G, Chord.D, Chord.Em, Chord.C, Chord.G, Chord.B7, Chord.B7);

    /** The same two, for the same notes, on the sunny side. */
    private static final List<Chord> SUNNY = List.of(Chord.G, Chord.G, Chord.G, Chord.G, Chord.C, Chord.C, Chord.G, Chord.G, Chord.C, Chord.D, Chord.G, Chord.D);
    private static final List<Chord> SUNNY_ROAD = List.of(Chord.C, Chord.G, Chord.D, Chord.Em, Chord.C, Chord.G, Chord.D, Chord.D);

    private record Note(int bar, double beat, double pitch, double beats, double hard, Touch touch) {
    }

    private static final List<Note> TUNE = List.of(
            new Note(0, 0, 71, 1.5, 1, LONG), new Note(0, 1.5, 69, .5, .8, PLAIN), new Note(0, 2, 67, .5, .8, PLAIN), new Note(0, 2.5, 64, 1.8, .9, SLUR),
            new Note(1, 1, 62, .5, .7, PLAIN), new Note(1, 1.5, 64, .5, .8, PLAIN), new Note(1, 2, 67, .5, .9, PLAIN), new Note(1, 2.5, 64, 1.4, .8, PLAIN),
            new Note(2, 0, 71, 1.5, 1, LONG), new Note(2, 1.5, 74, .5, .9, PLAIN), new Note(2, 2, 71, .5, .8, PLAIN), new Note(2, 2.5, 69, .5, .8, PLAIN),
            new Note(2, 3, 67, .5, .8, PLAIN), new Note(2, 3.5, 69, .5, .8, PLAIN),
            new Note(3, 0, 71, 3.2, 1, LONG),
            new Note(4, 0, 76, 1.5, 1, SLUR), new Note(4, 1.5, 74, .5, .8, PLAIN), new Note(4, 2, 72, .5, .8, PLAIN), new Note(4, 2.5, 69, 1.8, .9, LONG),
            new Note(5, 1, 69, .5, .7, PLAIN), new Note(5, 1.5, 72, .5, .8, PLAIN), new Note(5, 2, 74, .5, .9, PLAIN), new Note(5, 2.5, 72, .5, .8, PLAIN), new Note(5, 3, 69, 1, .8, PLAIN),
            new Note(6, 0, 71, 1.5, 1, LONG), new Note(6, 1.5, 69, .5, .8, PLAIN), new Note(6, 2, 67, .5, .8, PLAIN), new Note(6, 2.5, 64, 1.6, .9, SLUR),
            new Note(7, 1, 64, .5, .7, PLAIN), new Note(7, 1.5, 67, .5, .8, PLAIN), new Note(7, 2, 69, .5, .8, PLAIN), new Note(7, 2.5, 70, .5, .95, PLAIN),
            new Note(7, 3, 69, .5, .8, PLAIN), new Note(7, 3.5, 67, .5, .7, PLAIN),
            new Note(8, 0, 67, 1.5, .9, LONG), new Note(8, 1.5, 64, .5, .7, PLAIN), new Note(8, 2, 67, .5, .8, PLAIN), new Note(8, 2.5, 72, 1.4, 1, SLUR),
            new Note(9, 0, 71, 1, 1, PLAIN), new Note(9, 1, 69, .5, .8, PLAIN), new Note(9, 1.5, 66, .5, .8, PLAIN), new Note(9, 2, 63, 1, .8, PLAIN), new Note(9, 3, 66, 1, .9, PLAIN),
            new Note(10, 0, 64, 3.4, 1, SLUR),
            new Note(11, 1, 59, .5, .7, PLAIN), new Note(11, 1.5, 62, .5, .8, PLAIN), new Note(11, 2, 64, .5, .8, PLAIN), new Note(11, 2.5, 66, .5, .9, PLAIN), new Note(11, 3, 69, 1, .9, SLUR));

    /** In G it does not lean on the D sharp, and it comes home to another note. */
    private static final List<Note> SUNNY_TUNE = TUNE.stream().map(note -> note.pitch == 63 || note.bar == 10
            ? new Note(note.bar, note.beat, note.bar == 10 ? 67 : 62, note.beats, note.hard, note.touch) : note).toList();

    /** What the steel sings in between: bar, beat, note, beats. */
    private static final double[][] ROAD = {{0, 0, 76, 3}, {0, 3, 74, 1}, {1, 0, 71, 3.6}, {2, 0, 69, 2}, {2, 2, 74, 2}, {3, 0, 76, 3.6},
            {4, 0, 79, 3}, {4, 3, 76, 1}, {5, 0, 74, 3}, {5, 3, 71, 1}, {6, 0, 75, 2}, {6, 2, 78, 2}, {7, 0, 83, 3.4}};
    private static final double[][] SUNNY_WAY = {{0, 0, 76, 3}, {0, 3, 74, 1}, {1, 0, 71, 3.6}, {2, 0, 69, 2}, {2, 2, 74, 2}, {3, 0, 76, 3.6},
            {4, 0, 79, 3}, {4, 3, 76, 1}, {5, 0, 74, 3}, {5, 3, 71, 1}, {6, 0, 74, 2}, {6, 2, 78, 2}, {7, 0, 81, 3.4}};

    /** And under the tune, when it comes back. */
    private static final double[][] BENEATH = {{0, 0, 67, 3.6}, {2, 0, 67, 3.6}, {3, 0, 67, 3}, {4, 0, 72, 3.6}, {6, 0, 67, 3.6}, {8, 0, 64, 3.6}, {9, 0, 66, 3.6}, {10, 0, 71, 3.8}};

    /** The second of every two sixteenths comes a little late. */
    private static double lean(double beat) {
        double eighth = Math.floor(beat * 2) / 2, rest = beat - eighth;
        return eighth + (rest < 0.25 ? rest * 1.16 : 0.29 + (rest - 0.25) * 0.84);
    }

    // A piece, and who plays it ------------------------------------------------------------------

    /** One instrument. */
    private static final class Track {
        /** How much of what came before an effect is played, so that it knows what is still ringing. */
        static final int BEFORE = 3 * RATE;

        final Piece piece;
        final String name;
        final double pan;
        final double room;
        final double loud;
        double[] sound;

        Track(Piece piece, String name, double pan, double room, double loud) {
            this.piece = piece;
            this.name = name;
            this.pan = pan;
            this.room = room;
            this.loud = loud;
            this.sound = new double[piece.loop];
        }

        void put(double beat, double much, double[] what) {
            int at = (int) Math.round(beat * piece.beat * RATE);
            for (int i = 0; i < what.length; i++) {
                sound[Math.floorMod(at + i, sound.length)] += what[i] * much;
            }
        }

        void through(UnaryOperator<double[]> effect) {
            double[] in = new double[sound.length + BEFORE];
            for (int i = 0; i < in.length; i++) {
                in[i] = sound[Math.floorMod(i - BEFORE, sound.length)];
            }
            System.arraycopy(effect.apply(in), BEFORE, sound, 0, sound.length);
        }

        /** One hand on a bar that never leaves the strings: every note is slid into from the one before. */
        void slide(int bar, double[][] notes, double much) {
            double[] end = notes[notes.length - 1];
            double first = notes[0][0] * 4 + notes[0][1], beats = end[0] * 4 + end[1] + end[3] + 0.6 - first;
            double[] out = new double[(int) (beats * piece.beat * RATE)];
            double pitch = notes[0][2] - 2, turned = 0, volume = 0, since = 0;
            for (int i = 0, k = 0; i < out.length; i++) {
                double beat = first + i / (piece.beat * RATE);
                while (k + 1 < notes.length && beat >= notes[k + 1][0] * 4 + notes[k + 1][1]) {
                    k++;
                    since = 0;
                }
                since += 1.0 / RATE;
                boolean on = beat < notes[k][0] * 4 + notes[k][1] + notes[k][3];
                pitch += (notes[k][2] - pitch) * (1 - StrictMath.exp(-1.0 / RATE / 0.045));
                volume += ((on ? 1 : 0) * (0.62 + 0.38 * Math.min(1, since / 0.5)) - volume) * (1 - StrictMath.exp(-1.0 / RATE / (on ? 0.07 : 0.16)));
                turned += hertz(pitch + 0.16 * Math.min(1, Math.max(0, (since - 0.35) / 0.5)) * StrictMath.sin(TURN * 5.1 * i / RATE)) / RATE;
                double v = 0;
                for (int h = 1; h <= 7; h++) {
                    v += StrictMath.sin(TURN * turned * h) * StrictMath.pow(h, -1.5) * (h == 2 ? 1.3 : 1);
                }
                out[i] = v * volume;
            }
            put(bar * 4 + first, much, out);
        }
    }

    private static final class Piece {
        final String name;
        final double beat;
        final List<Chord> song;
        final int loop;
        final List<Track> tracks = new ArrayList<>();
        final List<Runnable> players = new ArrayList<>();

        Piece(String name, double bpm, List<List<Chord>> parts) {
            this.name = name;
            this.beat = 60 / bpm;
            this.song = parts.stream().flatMap(List::stream).toList();
            this.loop = (int) Math.round(song.size() * 4 * beat * RATE);
        }

        /**
         * @param pan  from -1 on the left to 1 on the right
         * @param room how much of it goes into the room
         * @param loud how loud it is to be, in decibels, for an ear
         */
        Track track(String name, double pan, double room, double loud) {
            Track track = new Track(this, name, pan, room, loud);
            tracks.add(track);
            return track;
        }

        int bars() {
            return song.size();
        }

        /** Chords held behind everything, by a machine nobody looks at. */
        void pad(Track pad, double top, DoubleUnaryOperator much) {
            for (int b = 0; b < bars(); b++) {
                for (int k = 0; k < 4; k++) {
                    double[] out = new double[(int) (5.2 * beat * RATE)];
                    for (int d = -1; d <= 1; d++) {
                        double pitch = hertz(song.get(b).tones[k] + d * 0.07), turned = (k * 0.31 + d * 0.17 + 1) % 1;
                        for (int i = 0; i < out.length; i++) {
                            turned = (turned + pitch / RATE) % 1;
                            double now = (double) i / RATE / beat;
                            out[i] += (2 * turned - 1) / 3 * Math.min(1, now / 1.1) * Math.min(1, (5.2 - now) / 1.2);
                        }
                    }
                    pad.put(b * 4, much.applyAsDouble(b), out);
                }
            }
            pad.through(in -> low(low(in, top), top * 1100 / 750));
        }

        /** The root, the fifth, and a step or two towards wherever it is going next. */
        void walk(Track bass, int b, Random random) {
            int root = song.get(b).deep(), next = song.get((b + 1) % bars()).deep();
            bass.put(b * 4, 1, string(root, 0.95 * beat, 1, BASS, random));
            bass.put(b * 4 + 2, 0.9, string(fifth(root), 0.95 * beat, .9, BASS, random));
            if (next != root) {
                int way = next > root ? -1 : 1;
                bass.put(b * 4 + 3, 0.8, string(next + 2 * way, 0.48 * beat, .8, BASS, random));
                bass.put(b * 4 + 3.5, 0.85, string(next + way, 0.48 * beat, .8, BASS, random));
            } else {
                bass.put(b * 4 + 3, 0.75, string(root, 0.9 * beat, .75, BASS, random));
            }
        }

        /** Hardly moving: one long note, and the fifth on its way out. */
        void stand(Track bass, int b, Random random) {
            int root = song.get(b).deep();
            bass.put(b * 4, 0.8, string(root, 2.6 * beat, .8, BASS, random));
            bass.put(b * 4 + 3, 0.6, string(fifth(root), 0.9 * beat, .7, BASS, random));
        }

        private static int fifth(int root) {
            return root + 7 > 40 ? root - 5 : root + 7;
        }

        void tune(Track lead, List<Note> notes, int bar, double much, Random random) {
            for (Note note : notes) {
                lead.put((bar + note.bar) * 4 + note.beat + random.nextGaussian() * 0.008, much, string(note.pitch, note.beats * beat * 0.97, note.hard, note.touch, random));
            }
        }

        /** The chord, cut short, between one beat and the next. */
        void chop(Track chop, int b, double much, Random random) {
            for (int q = 0; q < 4; q++) {
                for (int k = 0; k < 4; k++) {
                    chop.put(b * 4 + q + 0.5 + k * 0.012, much, string(song.get(b).tones[k], 0.13, q % 2 == 1 ? 0.95 : 0.7, CHOP, random));
                }
            }
        }
    }

    // The three of them --------------------------------------------------------------------------

    /** The road: a riff that starts nearly alone, the tune, a stretch with nothing on it, the tune with everybody, and a stop. */
    private static Piece flight() {
        Piece piece = new Piece("flight", 108, List.of(BLUES.subList(0, 8), BLUES, OPEN_ROAD, BLUES, List.of(Chord.Em, Chord.Em, Chord.Em, Chord.B7)));
        int theme = 8, road = 20, again = 28, stop = 40, bars = piece.bars();
        double beat = piece.beat;
        Track lead = piece.track("lead guitar", 0.12, 0.26, -20), low = piece.track("low guitar", -0.35, 0.16, -28), chop = piece.track("chops", 0.5, 0.14, -31);
        Track bass = piece.track("bass", 0, 0.03, -24.5), kick = piece.track("kick", 0, 0.04, -31), snare = piece.track("brushes", -0.12, 0.14, -30);
        Track shake = piece.track("shaker", 0.45, 0.08, -37), cymbals = piece.track("cymbals", -0.3, 0.2, -34), steel = piece.track("pedal steel", -0.2, 0.42, -26);
        Track pad = piece.track("pad", 0, 0.3, -35), open = piece.track("open strings", 0.55, 0.3, -30);

        piece.players.add(() -> {
            Random random = new Random(1);
            piece.tune(lead, TUNE, theme, 1, random);
            piece.tune(lead, TUNE, again, 1.15, random);
            // Two answers to the riff, so that it does not begin with nobody in front.
            double[][] answers = {{3, 2, 71, .5}, {3, 2.5, 69, .5}, {3, 3, 67, .5}, {3, 3.5, 64, 1.5}, {7, 1.5, 67, .5}, {7, 2, 69, .5}, {7, 2.5, 70, .5}, {7, 3, 69, .5}, {7, 3.5, 74, .5}};
            for (double[] note : answers) {
                lead.put(note[0] * 4 + note[1], 0.8, string(note[2], note[3] * beat, 0.75, PLAIN, random));
            }
            lead.through(in -> echo(tremolo(amplifier(in, 1.9, 5200), 5.4, 0.22), 0.125, 0.28, 0.24));
        });
        piece.players.add(() -> {
            Random random = new Random(2);
            double[][] riff = {{0, 0, .75, 1}, {.75, 0, .25, .6}, {1, 3, .5, .8}, {1.5, 5, 1, 1}, {2.5, 3, .5, .8}, {3, 0, .5, .8}, {3.5, -2, .5, .7}};
            double[][] turn = {{0, 0, .75, 1}, {.75, 0, .25, .6}, {1, 3, .5, .8}, {1.5, 5, .5, .9}, {2, 6, .5, 1}, {2.5, 5, .5, .8}, {3, 3, .5, .8}, {3.5, 0, .5, .7}};
            for (int b = 0; b < bars; b++) {
                if (b >= road && b < again) {
                    continue;
                }
                Chord chord = piece.song.get(b);
                boolean front = b < theme || b >= stop, major = chord == Chord.C || chord == Chord.B7;
                for (double[] note : b % 2 == 1 ? turn : riff) {
                    double step = !major ? note[1] : note[1] == 3 ? 4 : note[1] == 5 ? 7 : note[1] == 6 ? 10 : note[1];
                    low.put(b * 4 + lean(note[0]) + random.nextGaussian() * 0.006, front ? 1 : 0.8,
                            string((chord.root < 40 ? chord.root + 12 : chord.root) + step, note[2] * beat * 0.92, note[3], front ? LOW : PALM, random));
                }
            }
            low.through(in -> echo(amplifier(in, 1.6, 3600), 0.11, 0.2, 0.16));
        });
        piece.players.add(() -> {
            Random random = new Random(3);
            for (int b = 4; b < bars; b++) {
                if (b < stop || b == bars - 1) {
                    piece.chop(chop, b, b >= road && b < again ? 0.25 : b >= again ? 0.6 : 0.5, random);
                }
            }
            chop.through(in -> amplifier(high(in, 250), 1.1, 4800));
        });
        piece.players.add(() -> {
            Random random = new Random(4);
            for (int b = 0; b < bars; b++) {
                if (b >= stop && b < bars - 1) {
                    bass.put(b * 4, 1, string(piece.song.get(b).deep(), 0.9 * beat, 1, BASS, random));
                    bass.put(b * 4 + 1.5, 0.9, string(piece.song.get(b).deep() + 5, 0.9 * beat, .9, BASS, random));
                } else if (b >= road && b < again) {
                    piece.stand(bass, b, random);
                } else {
                    piece.walk(bass, b, random);
                }
            }
            bass.through(in -> low(low(amplifier(in, 1.2, 1500), 1200), 2200));
        });
        piece.players.add(() -> {
            double[] one = kick();
            for (int b = 0; b < bars; b++) {
                for (int q = 0; q < 4; q++) {
                    boolean resting = b >= road && b < again && q % 2 == 1 || b >= stop && b < bars - 1 && q > 0 && !(q == 2 && b == bars - 2);
                    if (!resting) {
                        kick.put(b * 4 + q, q % 2 == 0 ? 1 : 0.72, one);
                    }
                }
            }
        });
        piece.players.add(() -> {
            Random random = new Random(6);
            double[] train = {0.34, 0.20, 0.95, 0.30};
            for (int b = 0; b < bars; b++) {
                for (int i = 0; i < 16; i++) {
                    double hard = train[i % 4] * (0.9 + 0.2 * random.nextDouble());
                    if (b < 4) {
                        hard = b == 3 && i >= 8 ? 0.3 + 0.6 * (i - 8) / 7 : i % 8 == 4 ? 0.45 : 0;
                    }
                    if (b >= stop && b < bars - 1) {
                        hard = i == 4 || i == 12 ? 0.8 : 0;
                    }
                    if (b >= road && b < again) {
                        hard = i == 8 ? 0.8 : i % 4 == 2 ? 0.28 : 0.13;
                    }
                    if (b == bars - 1 || b == theme - 1 && i >= 8) {
                        hard = 0.35 + 0.6 * (i % 8) / 7;
                    }
                    if (hard > 0) {
                        snare.put(b * 4 + lean(i * 0.25) + random.nextGaussian() * 0.004, 1, brush(Math.min(1, hard), random));
                    }
                }
            }
        });
        piece.players.add(() -> {
            Random random = new Random(7);
            for (int b = road; b < stop; b++) {
                for (int i = 0; i < 16; i++) {
                    shake.put(b * 4 + lean(i * 0.25), 1, shaker(i % 4 == 2 ? 1 : i % 2 == 0 ? 0.6 : 0.4, random));
                }
            }
            for (int i = 0; i < 32; i++) {
                shake.put(i * 0.5, 0.8, shaker(i % 2 == 1 ? 1 : 0.5, random));
            }
        });
        piece.players.add(() -> {
            Random random = new Random(8);
            for (int b : new int[]{0, theme, road, road + 4, again, stop}) {
                cymbals.put(b * 4, b == road || b == again ? 1 : 0.7, cymbal(random));
            }
        });
        piece.players.add(() -> {
            steel.slide(road, ROAD, 1);
            steel.slide(again, BENEATH, 0.75);
            steel.through(in -> echo(low(in, 4200), beat * 0.75, 0.3, 0.22));
        });
        piece.players.add(() -> piece.pad(pad, 750, b -> b >= road && b < again ? 1 : b < theme ? 0.45 : 0.6));
        piece.players.add(() -> {
            Random random = new Random(11);
            strum(piece, open, road, again, 0.6, random);
            open.through(in -> echo(amplifier(in, 0.9, 5200), beat * 0.75, 0.3, 0.3));
        });
        return piece;
    }

    /** The strings of a chord one after the other, left to ring over each other. */
    private static void strum(Piece piece, Track open, int from, int to, double hard, Random random) {
        int[] order = {0, 2, 1, 3, 2, 3, 1, 2};
        for (int b = from; b < to; b++) {
            for (int i = 0; i < 8; i++) {
                open.put(b * 4 + i * 0.5, i % 4 == 0 ? 1 : 0.75, string(piece.song.get(b).tones[order[i]] + 12, 1.1 * piece.beat, hard, OPEN, random));
            }
        }
    }

    /** Parked, looking up: the same tune, slowly, with room around it. The steel has the last word. */
    private static Piece menu() {
        List<Chord> last = List.of(Chord.Em, Chord.Em, Chord.Am, Chord.Am, Chord.C, Chord.B7, Chord.Em, Chord.B7);
        Piece piece = new Piece("menu", 76, List.of(List.of(Chord.Em, Chord.C, Chord.G, Chord.D), BLUES, OPEN_ROAD, last));
        int theme = 4, road = 16, end = 24, bars = piece.bars();
        double beat = piece.beat;
        Track lead = piece.track("lead guitar", 0.15, 0.42, -22), open = piece.track("open strings", -0.4, 0.4, -27), steel = piece.track("pedal steel", 0.2, 0.5, -24.5);
        Track pad = piece.track("pad", 0, 0.45, -30), bass = piece.track("bass", 0, 0.05, -27), snare = piece.track("brushes", -0.15, 0.25, -37);
        Track shake = piece.track("shaker", 0.4, 0.2, -42), kick = piece.track("kick", 0, 0.05, -36), cymbals = piece.track("cymbals", -0.3, 0.35, -39);

        piece.players.add(() -> {
            piece.tune(lead, TUNE, theme, 1, new Random(21));
            lead.through(in -> echo(tremolo(amplifier(in, 0.8, 4200), 4.2, 0.28), beat * 0.75, 0.36, 0.32));
        });
        piece.players.add(() -> {
            strum(piece, open, 0, bars, 0.45, new Random(22));
            open.through(in -> echo(amplifier(in, 0.7, 4200), beat * 0.75, 0.34, 0.3));
        });
        piece.players.add(() -> {
            steel.slide(road, ROAD, 1);
            // The tune once more, without the bars that only repeat it.
            List<double[]> notes = new ArrayList<>();
            List<Integer> kept = List.of(0, 1, 4, 5, 8, 9, 10);
            for (Note note : TUNE) {
                if (kept.contains(note.bar)) {
                    notes.add(new double[]{kept.indexOf(note.bar), note.beat, note.pitch, note.beats * 0.98});
                }
            }
            steel.slide(end, notes.toArray(double[][]::new), 0.95);
            steel.through(in -> echo(low(in, 3600), beat * 0.75, 0.34, 0.28));
        });
        piece.players.add(() -> piece.pad(pad, 700, b -> b < theme || b >= road ? 1 : 0.7));
        piece.players.add(() -> {
            Random random = new Random(24);
            for (int b = theme; b < bars; b++) {
                piece.stand(bass, b, random);
            }
            bass.through(in -> low(low(amplifier(in, 0.9, 1300), 1000), 2000));
        });
        piece.players.add(() -> {
            Random random = new Random(25);
            for (int b = theme; b < bars - 1; b++) {
                for (int i : new int[]{4, 11, 12}) {
                    snare.put(b * 4 + lean(i * 0.25) + random.nextGaussian() * 0.006, 1, brush(i == 11 ? 0.2 : 0.55, random));
                }
            }
        });
        piece.players.add(() -> {
            Random random = new Random(26);
            for (int b = theme + 4; b < bars; b++) {
                for (int i = 0; i < 8; i++) {
                    shake.put(b * 4 + i * 0.5, 1, shaker(i % 2 == 1 ? 0.9 : 0.45, random));
                }
            }
        });
        piece.players.add(() -> {
            double[] one = kick();
            for (int b = theme; b < bars; b++) {
                kick.put(b * 4, 1, one);
                kick.put(b * 4 + 2.5, 0.6, one);
            }
        });
        piece.players.add(() -> {
            Random random = new Random(28);
            for (int b : new int[]{theme, road, end}) {
                cymbals.put(b * 4, 1, cymbal(random));
            }
        });
        return piece;
    }

    /** The yard: a banjo that cannot sit still, a wrench on a plate, and the tune on its sunny side. */
    private static Piece building() {
        Piece piece = new Piece("building", 120, List.of(SUNNY.subList(0, 8), SUNNY, SUNNY_ROAD, SUNNY, List.of(Chord.G, Chord.G, Chord.C, Chord.C, Chord.G, Chord.G, Chord.D, Chord.D)));
        int theme = 8, road = 20, again = 28, stop = 40, bars = piece.bars();
        double beat = piece.beat;
        Track lead = piece.track("lead guitar", 0.12, 0.22, -21), banjo = piece.track("banjo", -0.4, 0.16, -25.5), boogie = piece.track("boogie", 0.35, 0.14, -28);
        Track chop = piece.track("chops", 0.5, 0.12, -33), bass = piece.track("bass", 0, 0.03, -25), kick = piece.track("kick", 0, 0.04, -32);
        Track snare = piece.track("brushes", -0.12, 0.12, -32), claps = piece.track("claps", 0.2, 0.25, -33), plate = piece.track("wrench", -0.55, 0.3, -35);
        Track steel = piece.track("pedal steel", 0.2, 0.36, -26), cymbals = piece.track("cymbals", -0.3, 0.2, -37);

        piece.players.add(() -> {
            Random random = new Random(41);
            piece.tune(lead, SUNNY_TUNE, theme, 1, random);
            piece.tune(lead, SUNNY_TUNE, again, 1.1, random);
            lead.through(in -> echo(amplifier(in, 1.3, 5400), 0.11, 0.24, 0.2));
        });
        piece.players.add(() -> {
            // Three, three and two: the thumb and two fingers, going round.
            Random random = new Random(42);
            int[] roll = {1, 2, 3, 1, 2, 3, 1, 3};
            for (int b = 0; b < bars; b++) {
                double much = b < theme || b >= stop ? 1 : b >= road && b < again ? 0.8 : 0.62;
                for (int i = 0; i < 16; i++) {
                    int in = i % 8;
                    double pitch = piece.song.get(b).tones[roll[in]] + 12 + (i == 15 && b % 2 == 1 ? -2 : 0);
                    banjo.put(b * 4 + lean(i * 0.25) + random.nextGaussian() * 0.006, in % 3 == 0 ? much : much * 0.62, string(pitch, 0.3, in % 3 == 0 ? 0.95 : 0.7, BANJO, random));
                }
            }
            banjo.through(in -> bell(bell(high(in, 260), 620, 1.1, 5), 2900, 0.9, 3));
        });
        piece.players.add(() -> {
            Random random = new Random(43);
            int[] steps = {0, 4, 7, 9, 10, 9, 7, 4};
            for (int b = 4; b < bars; b++) {
                if (b >= road && b < again) {
                    continue;
                }
                Chord chord = piece.song.get(b);
                boolean front = b < theme || b >= stop;
                for (int i = 0; i < 8; i++) {
                    boogie.put(b * 4 + i * 0.5 + random.nextGaussian() * 0.006, front ? 1 : 0.75,
                            string((chord.root < 40 ? chord.root + 12 : chord.root) + steps[i], 0.46 * beat, i % 2 == 0 ? 0.95 : 0.7, front ? LOW : PALM, random));
                }
            }
            boogie.through(in -> echo(amplifier(in, 1.4, 3600), 0.1, 0.18, 0.14));
        });
        piece.players.add(() -> {
            Random random = new Random(44);
            for (int b = theme; b < stop; b++) {
                piece.chop(chop, b, b >= road && b < again ? 0.3 : 0.5, random);
            }
            chop.through(in -> amplifier(high(in, 250), 1.0, 5000));
        });
        piece.players.add(() -> {
            Random random = new Random(45);
            for (int b = 4; b < bars; b++) {
                if (b >= road && b < again) {
                    piece.stand(bass, b, random);
                } else {
                    piece.walk(bass, b, random);
                }
            }
            bass.through(in -> low(low(amplifier(in, 1.2, 1500), 1200), 2200));
        });
        piece.players.add(() -> {
            double[] one = kick();
            for (int b = 0; b < bars; b++) {
                for (int q = 0; q < 4; q += b >= road && b < again || b < 4 ? 2 : 1) {
                    kick.put(b * 4 + q, q % 2 == 0 ? 1 : 0.7, one);
                }
            }
        });
        piece.players.add(() -> {
            Random random = new Random(47);
            double[] shuffle = {0.30, 0.16, 0.85, 0.24};
            for (int b = 4; b < bars; b++) {
                for (int i = 0; i < 16; i++) {
                    double hard = shuffle[i % 4] * (0.9 + 0.2 * random.nextDouble()) * (b >= road && b < again ? 0.5 : 1);
                    if ((b == bars - 1 || b == theme - 1 || b == again - 1) && i >= 8) {
                        hard = 0.35 + 0.6 * (i - 8) / 7;
                    }
                    snare.put(b * 4 + lean(i * 0.25) + random.nextGaussian() * 0.004, 1, brush(Math.min(1, hard), random));
                }
            }
        });
        piece.players.add(() -> {
            Random random = new Random(48);
            for (int b = 0; b < bars; b++) {
                if (b < theme && b >= 4 || b >= again) {
                    claps.put(b * 4 + 1, 0.9, clap(random));
                    claps.put(b * 4 + 3, 1, clap(random));
                }
            }
        });
        piece.players.add(() -> {
            // Somebody who is working, and not always on the beat of the others.
            Random random = new Random(49);
            for (int b = 0; b < bars; b++) {
                if (b < theme || b >= stop || b % 4 == 3) {
                    plate.put(b * 4 + 1, 1, wrench(784, random));
                    plate.put(b * 4 + 2.5, 0.6, wrench(1175, random));
                    plate.put(b * 4 + 3, 0.9, wrench(784, random));
                }
            }
        });
        piece.players.add(() -> {
            steel.slide(road, SUNNY_WAY, 1);
            steel.through(in -> echo(low(in, 4200), beat * 0.75, 0.3, 0.2));
        });
        piece.players.add(() -> {
            Random random = new Random(51);
            for (int b : new int[]{theme, road, again, stop}) {
                cymbals.put(b * 4, 1, cymbal(random));
            }
        });
        return piece;
    }

    // Writing it down ----------------------------------------------------------------------------

    private static double[][] mixed(Piece piece) {
        piece.players.parallelStream().forEach(Runnable::run);
        int loop = piece.loop, before = 4 * RATE;
        double[][] out = new double[2][loop];
        double[] sent = new double[loop], in = new double[loop + before];
        for (Track track : piece.tracks) {
            double much = decibels(track.loud - heard(track.sound));
            double left = StrictMath.cos((track.pan + 1) * Math.PI / 4) * 1.414, right = StrictMath.sin((track.pan + 1) * Math.PI / 4) * 1.414;
            for (int i = 0; i < loop; i++) {
                double v = track.sound[i] * much;
                out[0][i] += v * left;
                out[1][i] += v * right;
                sent[i] += v * track.room;
            }
        }
        for (int i = 0; i < in.length; i++) {
            in[i] = sent[Math.floorMod(i - before, loop)];
        }
        double[][] room = reverb(high(in, 180), 1.25, 1.9);
        double sum = 0;
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < loop; i++) {
                out[side][i] += room[side][i + before] * 1.6;
                sum += out[side][i] * out[side][i];
            }
        }
        double much = decibels(-17.5) / Math.sqrt(sum / loop / 2);
        for (double[] side : out) {
            for (int i = 0; i < loop; i++) {
                double v = side[i] * much;
                // What sticks out is folded in, not cut.
                side[i] = Math.abs(v) > 0.5 ? Math.copySign(0.5 + 0.4 * StrictMath.tanh((Math.abs(v) - 0.5) / 0.4), v) : v;
            }
        }
        return out;
    }

    /** The same round with fewer samples in it, each worked out from the ones around it. */
    private static double[] fewer(double[] in) {
        int reach = 24;
        double[] out = new double[(int) Math.round((double) in.length * WRITTEN / RATE)];
        double step = (double) in.length / out.length, share = 0.96 / step;
        IntStream.range(0, out.length).parallel().forEach(i -> {
            double at = i * step, sum = 0, all = 0;
            for (int k = (int) Math.floor(at) - reach; k <= (int) at + reach + 1; k++) {
                double off = k - at;
                if (Math.abs(off) < reach + 1) {
                    double x = Math.PI * off * share, w = (off == 0 ? 1 : StrictMath.sin(x) / x) * (0.5 + 0.5 * StrictMath.cos(Math.PI * off / (reach + 1)));
                    sum += in[Math.floorMod(k, in.length)] * w;
                    all += w;
                }
            }
            out[i] = sum / all;
        });
        return out;
    }

    private static void write(double[][] sides, int rate, Path file) throws IOException {
        int many = sides[0].length, bytes = many * 4;
        ByteBuffer out = ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN);
        out.put("RIFF".getBytes()).putInt(36 + bytes).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 2)
                .putInt(rate).putInt(rate * 4).putShort((short) 4).putShort((short) 16).put("data".getBytes()).putInt(bytes);
        for (int i = 0; i < many; i++) {
            out.putShort((short) (sides[0][i] * 32767)).putShort((short) (sides[1][i] * 32767));
        }
        Files.write(file, out.array());
    }

    /** How loud each instrument is, four bars at a time: what there is to look at in place of listening. */
    private static void parts(Piece piece) {
        int stretch = piece.loop / (piece.bars() / 4);
        for (Track track : piece.tracks) {
            double much = decibels(track.loud - heard(track.sound));
            StringBuilder line = new StringBuilder(String.format("  %-13s", track.name));
            double[] ear = high(high(track.sound, 110), 60);
            for (int from = 0; from + stretch <= piece.loop; from += stretch) {
                double sum = 0;
                for (int i = from; i < from + stretch; i++) {
                    sum += ear[i] * ear[i] * much * much;
                }
                double said = 10 * Math.log10(sum / stretch + 1e-12);
                line.append(said < -60 ? "    ." : String.format("%5.0f", said));
            }
            System.out.println(line);
        }
    }

    public static void main(String[] args) throws IOException {
        Path folder = Path.of(args.length > 0 ? args[0] : "src/main/resources/music");
        Files.createDirectories(folder);
        List<String> wanted = List.of(args).subList(Math.min(1, args.length), args.length);
        for (Piece piece : List.of(menu(), building(), flight())) {
            if (!wanted.isEmpty() && !wanted.contains(piece.name)) {
                continue;
            }
            double[][] full = mixed(piece);
            if (Boolean.getBoolean("parts")) {
                parts(piece);
            }
            if (Boolean.getBoolean("full")) {
                write(full, RATE, folder.resolve(piece.name + "-full.wav"));
            }
            double[][] sides = {each(fewer(full[0]), v -> v * UNDER), each(fewer(full[1]), v -> v * UNDER)};
            write(sides, WRITTEN, folder.resolve(piece.name + ".wav"));
            double most = 0, seam = Math.abs(sides[0][0] - sides[0][sides[0].length - 1]), usual = 0;
            for (int i = 1; i < sides[0].length; i++) {
                most = Math.max(most, Math.max(Math.abs(sides[0][i]), Math.abs(sides[1][i])));
                usual = Math.max(usual, Math.abs(sides[0][i] - sides[0][i - 1]));
            }
            System.out.printf(Locale.ROOT, "  %-9s %5.1f s  %d bars  peak %.2f  the seam is a step of %.3f, the largest inside %.3f%n",
                    piece.name, sides[0].length / (double) WRITTEN, piece.bars(), most, seam, usual);
        }
    }
}
