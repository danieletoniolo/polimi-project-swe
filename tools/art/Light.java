import java.awt.image.BufferedImage;
import java.util.stream.IntStream;

/**
 * A picture kept as light rather than as colours: no ceiling on brightness while it is being
 * built, so glows add up the way they do through a lens, and one curve at the end that rolls the
 * highlights off like film instead of clipping them.
 */
final class Light {
    final int w, h;
    final float[] rgb;

    Light(int w, int h) {
        this.w = w;
        this.h = h;
        rgb = new float[w * h * 3];
    }

    /** A screen colour, as light. */
    static double[] of(int hex) {
        return new double[]{linear(hex >> 16 & 255), linear(hex >> 8 & 255), linear(hex & 255)};
    }

    private static double linear(int v) {
        return Math.pow(v / 255.0, 2.2);
    }

    void add(int x, int y, double[] colour, double amount) {
        if (x < 0 || y < 0 || x >= w || y >= h) return;
        int i = (y * w + x) * 3;
        rgb[i] += (float) (colour[0] * amount);
        rgb[i + 1] += (float) (colour[1] * amount);
        rgb[i + 2] += (float) (colour[2] * amount);
    }

    void scale(int x, int y, double amount) {
        int i = (y * w + x) * 3;
        rgb[i] *= (float) amount;
        rgb[i + 1] *= (float) amount;
        rgb[i + 2] *= (float) amount;
    }

    /** Laid over what is there, hiding that much of it. */
    void cover(int x, int y, double[] colour, double alpha) {
        if (x < 0 || y < 0 || x >= w || y >= h || alpha <= 0) return;
        scale(x, y, 1 - alpha);
        add(x, y, colour, alpha);
    }

    /** A soft round glow, falling off as light does. */
    void glow(double cx, double cy, double radius, double[] colour, double amount) {
        int x0 = (int) Math.max(0, cx - radius), x1 = (int) Math.min(w - 1, cx + radius);
        int y0 = (int) Math.max(0, cy - radius), y1 = (int) Math.min(h - 1, cy + radius);
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                double d = Math.hypot(x - cx, y - cy) / radius;
                if (d < 1) add(x, y, colour, amount * Math.pow(1 - d, 3) / (1 + 14 * d * d));
            }
        }
    }

    BufferedImage develop(double exposure) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        IntStream.range(0, h).parallel().forEach(y -> {
            for (int x = 0; x < w; x++) {
                int i = (y * w + x) * 3;
                // Half a level of noise hides the banding eight bits would leave in a dark sky.
                double grain = ((x * 374761393L + y * 668265263L ^ (x * 31L + y) * 1274126177L) >>> 7 & 1023) / 1023.0 - 0.5;
                int r = film(rgb[i] * exposure, grain), g = film(rgb[i + 1] * exposure, grain), b = film(rgb[i + 2] * exposure, grain);
                out.setRGB(x, y, r << 16 | g << 8 | b);
            }
        });
        return out;
    }

    private static int film(double v, double grain) {
        double toned = v * (2.51 * v + 0.03) / (v * (2.43 * v + 0.59) + 0.14);
        return (int) Math.clamp(Math.pow(Math.clamp(toned, 0.0, 1.0), 1 / 2.2) * 255 + grain * 1.6 + 0.5, 0, 255);
    }
}
