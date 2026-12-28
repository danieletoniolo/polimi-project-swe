import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.awt.image.WritableRaster;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Keeps a picture in 96 colours, each with its own transparency.
 *
 * What is drawn in flat tones has few colours to begin with, so nothing is lost to the eye and the
 * file is a quarter of the size. The colours are chosen by halving, again and again, the group that
 * is most spread out, and then settled by moving each one to the middle of what it stands for.
 *
 * Given a second picture, it keeps only what is not in that one: a module with a crate in it, without
 * the same module empty, is the crate, the shadow it casts and the line around it, ready to be laid
 * over the module again.
 *
 *   java tools/art/cards/Palette.java list.tsv     each line, with tabs: the picture, where to keep it, and what to leave out
 */
public class Palette {
    private static final int COLOURS = 96;

    /** How different a channel must be, out of 255, for a pixel to have changed. */
    private static final int NOTICEABLE = 5;

    /** How many pixels a patch needs to be something. */
    private static final int SPECK = 60;

    /** A colour of the picture: alpha, red, green, blue, and how many pixels have it. */
    private record Colour(int argb, double[] at, int count) {
    }

    public static void main(String[] args) throws Exception {
        List<String> lines = Files.readAllLines(Path.of(args[0]));
        long size = lines.parallelStream().mapToLong(line -> {
            String[] files = line.split("\t");
            File out = new File(files[1]);
            try {
                BufferedImage picture = ImageIO.read(new File(files[0]));
                if (files.length > 2) {
                    picture = without(picture, ImageIO.read(new File(files[2])));
                }
                ImageIO.write(reduce(picture), "png", out);
            } catch (Exception e) {
                throw new IllegalStateException(files[0], e);
            }
            return out.length();
        }).sum();
        System.out.printf("%d pictures, %d KB%n", lines.size(), size / 1024);
    }

    static BufferedImage without(BufferedImage in, BufferedImage other) {
        int w = in.getWidth(), h = in.getHeight();
        int[] here = in.getRGB(0, 0, w, h, null, 0, w), there = other.getRGB(0, 0, w, h, null, 0, w);
        boolean[] added = new boolean[w * h];
        for (int i = 0; i < added.length; i++) {
            for (int c = 0; c < 32; c += 8) {
                added[i] |= Math.abs((here[i] >> c & 255) - (there[i] >> c & 255)) > NOTICEABLE;
            }
        }
        // A few pixels on their own are chance: noise outside of it, or the same colour in both inside.
        flipSpecks(added, w, true);
        flipSpecks(added, w, false);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < added.length; i++) {
            out.setRGB(i % w, i / w, added[i] ? here[i] : 0);
        }
        return out;
    }

    /** Turns into the other kind every patch of this kind that is too small to be anything. */
    private static void flipSpecks(boolean[] map, int w, boolean kind) {
        boolean[] seen = new boolean[map.length];
        int[] patch = new int[map.length];
        for (int start = 0; start < map.length; start++) {
            if (seen[start] || map[start] != kind) {
                continue;
            }
            int size = 1;
            patch[0] = start;
            seen[start] = true;
            for (int k = 0; k < size; k++) {
                int x = patch[k] % w, y = patch[k] / w;
                for (int[] to : new int[][]{{x - 1, y}, {x + 1, y}, {x, y - 1}, {x, y + 1}}) {
                    int next = to[1] * w + to[0];
                    if (to[0] >= 0 && to[0] < w && to[1] >= 0 && next < map.length && !seen[next] && map[next] == kind) {
                        seen[next] = true;
                        patch[size++] = next;
                    }
                }
            }
            for (int k = 0; k < size && size < SPECK; k++) {
                map[patch[k]] = !kind;
            }
        }
    }

    static BufferedImage reduce(BufferedImage in) {
        int w = in.getWidth(), h = in.getHeight();
        int[] pixels = in.getRGB(0, 0, w, h, null, 0, w);
        Map<Integer, Integer> counts = new HashMap<>();
        for (int i = 0; i < pixels.length; i++) {
            if (pixels[i] >>> 24 == 0) {
                pixels[i] = 0;
            }
            counts.merge(pixels[i], 1, Integer::sum);
        }
        // Sorted, so that the same picture always comes out the same.
        Colour[] colours = counts.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> new Colour(e.getKey(), new double[]{e.getKey() >>> 24, e.getKey() >> 16 & 255, e.getKey() >> 8 & 255, e.getKey() & 255}, e.getValue()))
                .toArray(Colour[]::new);

        List<Colour[]> groups = new ArrayList<>();
        List<double[]> spreads = new ArrayList<>();
        groups.add(colours);
        spreads.add(spread(colours));
        while (groups.size() < COLOURS) {
            int widest = IntStream.range(0, groups.size()).reduce((a, b) -> spreads.get(b)[1] > spreads.get(a)[1] ? b : a).orElseThrow();
            if (spreads.get(widest)[1] == 0) {
                break;
            }
            Colour[] group = groups.remove(widest);
            int axis = (int) spreads.remove(widest)[0];
            double middle = middle(group)[axis];
            for (Colour[] half : List.of(Arrays.stream(group).filter(c -> c.at[axis] <= middle).toArray(Colour[]::new),
                    Arrays.stream(group).filter(c -> c.at[axis] > middle).toArray(Colour[]::new))) {
                groups.add(half);
                spreads.add(spread(half));
            }
        }

        double[][] palette = groups.stream().map(Palette::middle).toArray(double[][]::new);
        int[] nearest = new int[colours.length];
        for (int round = 0; round < 4; round++) {
            for (int i = 0; i < colours.length; i++) {
                nearest[i] = nearest(palette, colours[i].at);
            }
            for (int p = 0; p < palette.length; p++) {
                int of = p;
                Colour[] mine = IntStream.range(0, colours.length).filter(i -> nearest[i] == of).mapToObj(i -> colours[i]).toArray(Colour[]::new);
                if (mine.length > 0) {
                    palette[p] = middle(mine);
                }
            }
        }

        byte[][] channels = new byte[4][palette.length];
        for (int p = 0; p < palette.length; p++) {
            for (int c = 0; c < 4; c++) {
                channels[c][p] = (byte) Math.round(palette[p][c]);
            }
        }
        Map<Integer, Integer> places = new HashMap<>();
        for (Colour colour : colours) {
            places.put(colour.argb, nearest(palette, colour.at));
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_INDEXED,
                new IndexColorModel(8, palette.length, channels[1], channels[2], channels[3], channels[0]));
        WritableRaster raster = out.getRaster();
        for (int i = 0; i < pixels.length; i++) {
            raster.setSample(i % w, i / w, 0, places.get(pixels[i]));
        }
        return out;
    }

    private static double[] middle(Colour[] group) {
        double[] sum = new double[4];
        long count = 0;
        for (Colour colour : group) {
            for (int c = 0; c < 4; c++) {
                sum[c] += colour.at[c] * colour.count;
            }
            count += colour.count;
        }
        for (int c = 0; c < 4; c++) {
            sum[c] /= count;
        }
        return sum;
    }

    /** The channel a group is most spread along, and by how much. */
    private static double[] spread(Colour[] group) {
        double[] middle = middle(group), sum = new double[4];
        for (Colour colour : group) {
            for (int c = 0; c < 4; c++) {
                sum[c] += colour.count * (colour.at[c] - middle[c]) * (colour.at[c] - middle[c]);
            }
        }
        int axis = 0;
        for (int c = 1; c < 4; c++) {
            if (sum[c] > sum[axis]) {
                axis = c;
            }
        }
        return new double[]{axis, sum[axis]};
    }

    private static int nearest(double[][] palette, double[] at) {
        int best = 0;
        double least = Double.MAX_VALUE;
        for (int p = 0; p < palette.length; p++) {
            double far = 0;
            for (int c = 0; c < 4; c++) {
                far += (palette[p][c] - at[c]) * (palette[p][c] - at[c]);
            }
            if (far < least) {
                least = far;
                best = p;
            }
        }
        return best;
    }
}
