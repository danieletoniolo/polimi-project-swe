import java.util.Random;

/** Gradient noise and the few ways of stacking it that gas, dust and planets are made of. */
final class Noise {
    private final int[] table = new int[512];

    Noise(long seed) {
        Random random = new Random(seed);
        int[] shuffled = new int[256];
        for (int i = 0; i < 256; i++) shuffled[i] = i;
        for (int i = 255; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int t = shuffled[i];
            shuffled[i] = shuffled[j];
            shuffled[j] = t;
        }
        for (int i = 0; i < 512; i++) table[i] = shuffled[i & 255];
    }

    private static double ease(double t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static double slope(int hash, double x, double y) {
        return switch (hash & 7) {
            case 0 -> x + y;
            case 1 -> x - y;
            case 2 -> -x + y;
            case 3 -> -x - y;
            case 4 -> 1.414 * x;
            case 5 -> -1.414 * x;
            case 6 -> 1.414 * y;
            default -> -1.414 * y;
        };
    }

    /** Between -1 and 1, roughly, and smooth. */
    double at(double x, double y) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        double fx = x - xi, fy = y - yi;
        int a = table[(xi & 255)] + (yi & 255), b = table[(xi + 1) & 255] + (yi & 255);
        double u = ease(fx), v = ease(fy);
        double top = lerp(slope(table[a & 511], fx, fy), slope(table[b & 511], fx - 1, fy), u);
        double bottom = lerp(slope(table[(a + 1) & 511], fx, fy - 1), slope(table[(b + 1) & 511], fx - 1, fy - 1), u);
        return lerp(top, bottom, v);
    }

    /** Clouds: each octave half as strong and twice as fine as the one before. */
    double fbm(double x, double y, int octaves) {
        double sum = 0, strength = 0.5, norm = 0;
        for (int i = 0; i < octaves; i++) {
            sum += at(x, y) * strength;
            norm += strength;
            // Turned a little each time, or the grid the noise is built on shows through.
            double nx = 1.62 * x - 1.18 * y + 17.3;
            y = 1.18 * x + 1.62 * y - 9.1;
            x = nx;
            strength *= 0.5;
        }
        return sum / norm;
    }

    /** Filaments: the creases of the noise instead of its hills. */
    double ridged(double x, double y, int octaves) {
        double sum = 0, strength = 0.5, norm = 0;
        for (int i = 0; i < octaves; i++) {
            double r = 1 - Math.abs(at(x, y)) * 1.6;
            sum += Math.max(0, r) * Math.max(0, r) * strength;
            norm += strength;
            double nx = 1.62 * x - 1.18 * y + 5.7;
            y = 1.18 * x + 1.62 * y + 31.4;
            x = nx;
            strength *= 0.52;
        }
        return sum / norm;
    }

    static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    static double smooth(double from, double to, double x) {
        double t = Math.clamp((x - from) / (to - from), 0.0, 1.0);
        return t * t * (3 - 2 * t);
    }
}
