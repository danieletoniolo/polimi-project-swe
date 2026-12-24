import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import java.util.stream.IntStream;

/**
 * Paints the space the game is played in: one sky for building, one for flying.
 *
 * The boxed game's illustration is a crowd of characters, which is right for a title screen and
 * wrong behind a board: every panel was read against somebody's face. These are skies with a
 * place in them, dark where the pieces go and bright where they do not.
 *
 *   java tools/art/Space.java src/main/resources/image/space
 */
public class Space {
    private static final int W = 2560, H = 1440;

    public static void main(String[] args) throws Exception {
        File out = new File(args.length > 0 ? args[0] : "src/main/resources/image/space");
        out.mkdirs();
        write(flight(), new File(out, "flight.jpg"));
        write(dock(), new File(out, "dock.jpg"));
        System.out.println("skies in " + out);
    }

    /** Magenta and violet, a hot young star off to the left, a planet's edge along the bottom. */
    static BufferedImage flight() {
        Light sky = new Light(W, H);
        gas(sky, 71, 1.15, new int[]{0x07051A, 0x2A1266, 0x7A2AA8, 0xD0468F, 0xFFB27A}, 0.30, 0.34);
        stars(sky, 71, 5200, 260, 9);
        sky.glow(W * 0.27, H * 0.20, 900, Light.of(0xFF9A66), 1.1);
        sky.glow(W * 0.27, H * 0.20, 210, Light.of(0xFFE3C4), 3.2);
        horizon(sky, W * 0.60, H * 3.02, H * 2.16, Light.of(0x5E7CFF), Light.of(0xFF7FC8));
        moon(sky, W * 0.955, H * 0.16, 74, 5, Light.of(0xB79CD6), W * 0.27, H * 0.20);
        vignette(sky);
        return sky.develop(1.05);
    }

    /** Blue and quiet, with a ringed planet: the yard is parked somewhere, and there is time. */
    static BufferedImage dock() {
        Light sky = new Light(W, H);
        gas(sky, 19, 0.95, new int[]{0x050A1C, 0x0E2C66, 0x2A62B8, 0x6B55C9, 0xFFC78A}, 0.70, 0.18);
        stars(sky, 19, 5600, 240, 7);
        sky.glow(W * 0.80, H * 0.06, 1000, Light.of(0x7FA8FF), 0.8);
        sky.glow(W * 0.80, H * 0.06, 170, Light.of(0xEAF2FF), 2.6);
        ringed(sky, W * 0.055, H * 0.60, 330, Light.of(0xE0A070), W * 0.80, H * 0.06);
        vignette(sky);
        return sky.develop(1.0);
    }

    /**
     * Gas, lit from inside. The noise is bent by other noise, but gently: bent hard it stops being
     * cloud and turns into marble. Dust takes light away afterwards, in lanes.
     */
    private static void gas(Light sky, long seed, double strength, int[] hex, double brightX, double brightY) {
        Noise noise = new Noise(seed), dust = new Noise(seed * 7 + 3), hue = new Noise(seed * 13 + 5);
        double[][] c = new double[hex.length][];
        for (int i = 0; i < hex.length; i++) c[i] = Light.of(hex[i]);
        IntStream.range(0, H).parallel().forEach(y -> {
            for (int x = 0; x < W; x++) {
                double px = x / 760.0, py = y / 760.0;
                double qx = noise.fbm(px + 3.1, py + 7.7, 3), qy = noise.fbm(px + 5.2, py + 1.3, 3);
                double billow = noise.fbm(px * 1.3 + 0.75 * qx, py * 1.3 + 0.75 * qy, 8) * 0.5 + 0.5;
                double threads = noise.ridged(px * 1.5 + 0.6 * qy, py * 1.5 + 0.6 * qx, 7);
                double lanes = dust.fbm(px * 1.5 + 0.9 * qx, py * 2.1 + 0.9 * qy, 8) * 0.5 + 0.5;
                double warm = hue.fbm(px * 0.7, py * 0.7, 3) * 0.5 + 0.5;

                double dx = x / (double) W - brightX + qx * 0.10, dy = (y / (double) H - brightY) * 0.62 + qy * 0.08;
                double near = Math.exp(-(dx * dx + dy * dy) * 8.5);
                double body = Noise.smooth(0.30, 0.88, billow) * (0.13 + near) * strength;
                sky.add(x, y, c[0], 1.0);
                sky.add(x, y, c[1], body * 2.0);
                sky.add(x, y, c[2], body * Noise.smooth(0.35, 0.80, billow * 0.6 + warm * 0.4) * 1.25);
                sky.add(x, y, c[3], body * near * Noise.smooth(0.25, 0.85, threads) * 1.15);
                sky.add(x, y, c[4], body * near * near * Math.pow(threads, 3) * 1.1);
                sky.scale(x, y, 1 - 0.88 * Noise.smooth(0.50, 0.74, lanes) * (0.55 + 0.45 * near));
            }
        });
    }

    private static void stars(Light sky, long seed, int faint, int middling, int bright) {
        Random random = new Random(seed);
        for (int i = 0; i < faint; i++) {
            double power = Math.pow(random.nextDouble(), 5) * 1.4 + 0.05;
            sky.add(random.nextInt(W), random.nextInt(H), tint(random), power);
        }
        for (int i = 0; i < middling; i++) {
            sky.glow(random.nextInt(W), random.nextInt(H), 5 + random.nextDouble() * 6, tint(random), 0.5 + random.nextDouble() * 1.4);
        }
        for (int i = 0; i < bright; i++) {
            double x = random.nextInt(W), y = random.nextInt(H) * 0.8, size = 14 + random.nextDouble() * 26;
            double[] colour = tint(random);
            sky.glow(x, y, size * 0.45, colour, 5);
            sky.glow(x, y, size * 1.9, colour, 0.35);
            for (int d = (int) -size * 2; d <= size * 2; d++) {
                double fade = Math.pow(1 - Math.abs(d) / (size * 2), 4) * 1.1;
                sky.add((int) x + d, (int) y, colour, fade);
                sky.add((int) x, (int) y + d, colour, fade);
            }
        }
    }

    private static double[] tint(Random random) {
        int[] colours = {0xFFFFFF, 0xCFE0FF, 0xA9C4FF, 0xFFF1D6, 0xFFD2A6};
        return Light.of(colours[random.nextInt(colours.length)]);
    }

    /** The lit edge of a world too big to fit: a thin bright line, air above it, night below. */
    private static void horizon(Light sky, double cx, double cy, double radius, double[] air, double[] dawn) {
        Noise land = new Noise(404);
        IntStream.range(0, H).parallel().forEach(y -> {
            for (int x = 0; x < W; x++) {
                double d = Math.hypot(x - cx, y - cy) - radius;
                double along = Math.exp(-Math.pow((x / (double) W - 0.30) * 1.9, 2));
                if (d < 0) {
                    double depth = -d;
                    double solid = Noise.smooth(0, 5, depth);
                    double cloud = land.fbm(x / 170.0, (y + depth * 1.8) / 46.0, 5) * 0.5 + 0.5;
                    double lit = Math.exp(-depth / 95) * (0.25 + along);
                    // Up to the line itself the air still shows, or the edge gets a dark outline.
                    sky.add(x, y, air, 0.22 + 0.95 * along);
                    sky.add(x, y, dawn, along * 1.5);
                    sky.scale(x, y, 1 - solid);
                    sky.add(x, y, Light.of(0x06091F), solid);
                    sky.add(x, y, air, solid * lit * (0.30 + 0.9 * Noise.smooth(0.42, 0.75, cloud)));
                    sky.add(x, y, dawn, solid * Math.exp(-depth / 26) * along * 0.7);
                } else if (d < 240) {
                    sky.add(x, y, air, Math.exp(-d / 34) * (0.22 + 0.95 * along));
                    sky.add(x, y, dawn, Math.exp(-d / 9) * along * 1.5);
                }
            }
        });
    }

    private static void moon(Light sky, double cx, double cy, double r, long seed, double[] ground, double sunX, double sunY) {
        ball(sky, cx, cy, r, sunX, sunY, (nx, ny, light) -> {
            Noise n = new Noise(seed);
            double crust = 0.55 + 0.6 * n.fbm(nx * 2.4, ny * 2.4, 5) - 0.35 * Noise.smooth(0.55, 0.9, n.ridged(nx * 1.6 + 3, ny * 1.6, 4));
            return new double[]{ground[0] * crust, ground[1] * crust, ground[2] * crust};
        }, Light.of(0x9A7BD0), 0.35);
    }

    private static void ringed(Light sky, double cx, double cy, double r, double[] ground, double sunX, double sunY) {
        ring(sky, cx, cy, r, false);
        Noise n = new Noise(88);
        ball(sky, cx, cy, r, sunX, sunY, (nx, ny, light) -> {
            // A gas giant: bands, bent where they rub against each other.
            double lat = ny * 0.94 + nx * 0.34 + 0.045 * n.fbm(nx * 3, ny * 9, 5);
            double band = 0.62 + 0.30 * Math.sin(lat * 17) + 0.22 * n.fbm(lat * 11, nx * 0.7, 4);
            return new double[]{ground[0] * band, ground[1] * band * (0.92 + 0.10 * Math.sin(lat * 9)), ground[2] * band};
        }, Light.of(0xFFB98A), 0.55);
        ring(sky, cx, cy, r, true);
    }

    private static void ring(Light sky, double cx, double cy, double r, boolean front) {
        Noise n = new Noise(12);
        double tilt = -0.34, squash = 0.20;
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                double dx = x - cx, dy = y - cy;
                double u = dx * Math.cos(tilt) - dy * Math.sin(tilt), v = (dx * Math.sin(tilt) + dy * Math.cos(tilt)) / squash;
                double d = Math.hypot(u, v) / r;
                if (d < 1.28 || d > 2.25 || v > 0 != front) continue;
                double grooves = 0.55 + 0.45 * n.fbm(d * 26, 0.5, 4);
                double gap = 1 - Noise.smooth(0, 0.03, 0.03 - Math.abs(d - 1.83)) * 0.9;
                double edge = Noise.smooth(1.28, 1.36, d) * (1 - Noise.smooth(2.12, 2.25, d));
                sky.cover(x, y, Light.of(0xD9B48C), edge * grooves * gap * 0.62);
            }
        }
    }

    private interface Surface {
        double[] at(double nx, double ny, double light);
    }

    private static void ball(Light sky, double cx, double cy, double r, double sunX, double sunY,
                             Surface surface, double[] air, double haze) {
        double sx = sunX - cx, sy = sunY - cy, sz = r * 2.2, sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
        double lx = sx / sl, ly = sy / sl, lz = sz / sl;
        double reach = r * 1.22;
        for (int y = (int) Math.max(0, cy - reach); y < Math.min(H, cy + reach); y++) {
            for (int x = (int) Math.max(0, cx - reach); x < Math.min(W, cx + reach); x++) {
                double nx = (x - cx) / r, ny = (y - cy) / r, d = Math.hypot(nx, ny);
                double facing = Math.max(0, (nx * lx + ny * ly) / Math.max(d, 1e-6));
                if (d <= 1.003) {
                    double nz = Math.sqrt(Math.max(0, 1 - d * d));
                    double light = Noise.smooth(-0.12, 0.95, nx * lx + ny * ly + nz * lz);
                    double[] ground = surface.at(nx / (0.35 + nz), ny / (0.35 + nz), light);
                    sky.cover(x, y, new double[]{ground[0] * light, ground[1] * light, ground[2] * light}, Noise.smooth(1.003, 0.992, d));
                    sky.add(x, y, air, Math.pow(1 - nz, 3) * light * haze);
                } else {
                    sky.add(x, y, air, Math.exp(-(d - 1) * 26) * facing * haze * 0.8);
                }
            }
        }
    }

    private static void vignette(Light sky) {
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                double dx = x / (double) W - 0.5, dy = y / (double) H - 0.5;
                sky.scale(x, y, 1 - 0.55 * Noise.smooth(0.12, 0.62, dx * dx * 1.2 + dy * dy * 1.3));
            }
        }
    }

    static void write(BufferedImage image, File file) throws Exception {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
        ImageWriteParam how = writer.getDefaultWriteParam();
        how.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
        how.setCompressionQuality(0.90f);
        file.delete();
        try (var stream = ImageIO.createImageOutputStream(file)) {
            writer.setOutput(stream);
            writer.write(null, new IIOImage(image, null, null), how);
        }
        writer.dispose();
    }
}
