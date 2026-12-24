import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.stream.IntStream;

/**
 * Cuts the modules out of the square of night sky each is printed on.
 *
 * On cardboard the square is the tile. On a screen it is a black box around every module, and a
 * finished ship read as a crossword. Without it the pipes meet pipes, the sky shows between them
 * and the ship is one object.
 *
 *   java tools/art/Tiles.java tools/art/tiles src/main/resources/image/components
 */
public class Tiles {
    /** Darker than this is sky or ink; everything the illustrator painted is brighter. */
    private static final int DARK = 40;

    public static void main(String[] args) throws Exception {
        File in = new File(args[0]), out = new File(args[1]);
        out.mkdirs();
        File[] tiles = in.listFiles((_, name) -> name.matches("\\d+\\.jpg"));
        Arrays.stream(tiles).parallel().forEach(tile -> {
            try {
                ImageIO.write(cut(ImageIO.read(tile)), "png", new File(out, tile.getName().replace(".jpg", ".png")));
            } catch (Exception e) {
                throw new IllegalStateException(tile.getName(), e);
            }
        });
        System.out.println(tiles.length + " modules in " + out);
    }

    static BufferedImage cut(BufferedImage tile) {
        int w = tile.getWidth(), h = tile.getHeight();
        boolean[] dark = new boolean[w * h];
        for (int i = 0; i < dark.length; i++) dark[i] = brightest(tile.getRGB(i % w, i / w)) < DARK;

        // The stars printed in the sky are part of it: specks of light with nothing but dark around.
        for (int[] speck : patches(dark, w, h, false)) {
            if (speck.length < 60) for (int i : speck) dark[i] = true;
        }

        // The outlines are as dark as the sky but thin, so whatever survives being shrunk is sky.
        boolean[] core = shrink(dark, w, h, 3);
        for (int[] patch : patches(core, w, h, true)) {
            if (patch.length < 12) for (int i : patch) core[i] = false;
        }
        boolean[] sky = grow(core, w, h, 2);
        for (int i = 0; i < sky.length; i++) sky[i] &= dark[i];

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        IntStream.range(0, w * h).forEach(i -> {
            int x = i % w, y = i / w, clear = 0, seen = 0;
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    if (x + dx < 0 || y + dy < 0 || x + dx >= w || y + dy >= h) continue;
                    int weight = (2 - Math.abs(dx)) * (2 - Math.abs(dy));
                    seen += weight;
                    if (sky[(y + dy) * w + x + dx]) clear += weight;
                }
            }
            int alpha = 255 - 255 * clear / seen;
            out.setRGB(x, y, alpha << 24 | tile.getRGB(x, y) & 0xFFFFFF);
        });
        return out;
    }

    private static int brightest(int rgb) {
        return Math.max(rgb >> 16 & 255, Math.max(rgb >> 8 & 255, rgb & 255));
    }

    /** The connected patches of the mask, or of what the mask leaves out. */
    private static Iterable<int[]> patches(boolean[] mask, int w, int h, boolean of) {
        var found = new java.util.ArrayList<int[]>();
        boolean[] seen = new boolean[w * h];
        ArrayDeque<Integer> next = new ArrayDeque<>();
        for (int start = 0; start < mask.length; start++) {
            if (seen[start] || mask[start] != of) continue;
            var patch = new java.util.ArrayList<Integer>();
            next.add(start);
            seen[start] = true;
            while (!next.isEmpty()) {
                int i = next.poll(), x = i % w, y = i / w;
                patch.add(i);
                for (int d = 0; d < 4; d++) {
                    int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0), ny = y + (d == 2 ? 1 : d == 3 ? -1 : 0);
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                    int n = ny * w + nx;
                    if (!seen[n] && mask[n] == of) {
                        seen[n] = true;
                        next.add(n);
                    }
                }
            }
            found.add(patch.stream().mapToInt(Integer::intValue).toArray());
        }
        return found;
    }

    private static boolean[] shrink(boolean[] mask, int w, int h, int r) {
        boolean[] out = new boolean[mask.length];
        for (int i = 0; i < out.length; i++) out[i] = mask[i] && !near(mask, w, h, i, r, false);
        return out;
    }

    private static boolean[] grow(boolean[] mask, int w, int h, int r) {
        boolean[] out = new boolean[mask.length];
        for (int i = 0; i < out.length; i++) out[i] = near(mask, w, h, i, r, true);
        return out;
    }

    private static boolean near(boolean[] mask, int w, int h, int i, int r, boolean value) {
        int x = i % w, y = i / w;
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                if (dx * dx + dy * dy > r * r + 1) continue;
                int nx = x + dx, ny = y + dy;
                if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                if (mask[ny * w + nx] == value) return true;
            }
        }
        return false;
    }
}
