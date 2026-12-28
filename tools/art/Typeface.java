import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.awt.geom.Rectangle2D;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Cuts Lamiera, the typeface of the titles and of the numbers, and writes it as a font.
 *
 * They are the letters of the game's name, narrower: straight cuts only, as if made out of sheet metal
 * with the corners taken off. A small letter is the same as its capital, and capitals and digits stand
 * in the exact middle of their line.
 *
 *   java tools/art/Typeface.java src/main/resources/font
 */
public class Typeface {
    /** The em, and how much of it one unit of the drawings below is: a letter is two units high. */
    private static final int EM = 1000, UNIT = 430;
    private static final int ASCENT = 1180, DESCENT = 320;

    /** A stem, a bar, the space between two letters, and how much is taken off a corner. */
    private static final double S = 0.36, B = 0.33, GAP = 0.14, CUT = 0.24, IN = 0.08;

    /** How wide most letters are, and how high they all are. */
    private static final double W = 1.04, H = 2;

    private record Glyph(Area shape, double width) {
    }

    private static final Map<Integer, Glyph> GLYPHS = new TreeMap<>();

    public static void main(String[] args) throws IOException {
        letters();
        digits();
        signs();
        accents();
        for (int c = 'a'; c <= 'z'; c++) {
            GLYPHS.put(c, GLYPHS.get(c - 'a' + 'A'));
        }
        Path out = Path.of(args[0], "Lamiera-Regular.ttf");
        Files.write(out, font());
        System.out.println(GLYPHS.size() + " characters in " + out);
    }

    // ---- The letters ---------------------------------------------------------------------------

    private static void letters() {
        double m = 1.02; // where the middle bars are
        put('A', 1.12, minus(meet(poly(0, 0, 0.16, H, 0.96, H, 1.12, 0), plate(0, 0, 1.12, H, 0.36, 0.36, 0, 0)),
                poly(0.34, 0, 0.375, 0.44, 0.745, 0.44, 0.78, 0), poly(0.402, 0.76, 0.46, H - B - 0.06, 0.52, H - B, 0.60, H - B, 0.66, H - B - 0.06, 0.718, 0.76)));
        put('B', W, minus(plate(0, 0, W, H, 0, CUT, CUT, 0), poly(W, m + 0.13, W - 0.13, m, W, m - 0.13), hole(S, B, W - S, m - B / 2, false, true), hole(S, m + B / 2, W - S, H - B, false, true)));
        put('C', W, minus(ring(0, W), box(W / 2, 0.76, W, 1.24)));
        put('D', W, minus(plate(0, 0, W, H, 0, 0.32, 0.32, 0), plate(S, B, W - S, H - B, 0, 0.14, 0.14, 0)));
        put('E', 0.92, join(box(0, 0, S, H), box(0, 0, 0.92, B), box(0, m - B / 2, 0.82, m + B / 2), box(0, H - B, 0.92, H)));
        put('F', 0.90, join(box(0, 0, S, H), box(0, m - B / 2 - 0.06, 0.80, m + B / 2 - 0.06), box(0, H - B, 0.90, H)));
        put('G', W, join(minus(ring(0, W), box(W / 2, 0.90, W, 1.30)), box(0.52, 0.74, W, m + 0.05)));
        put('H', 1.06, join(box(0, 0, S, H), box(1.06 - S, 0, 1.06, H), box(0, m - B / 2, 1.06, m + B / 2)));
        put('I', S, box(0, 0, S, H));
        put('J', 0.92, minus(plate(0, 0, 0.92, H, 0, 0, CUT, CUT), hole(S - 0.04, B, 0.92 - S, 3, true, true), box(-1, 0.74, 0.92 - S, 3)));
        put('K', 1.10, join(box(0, 0, S, H), meet(box(S - 0.02, 0, 1.10, H), join(bar(0.10, 0.62, 0.90, 2.10, 0.185), meet(bar(0.36, 1.26, 0.90, -0.10, 0.185), box(0, 0, 2, 1.26))))));
        put('L', 0.90, join(box(0, 0, S, H), box(0, 0, 0.90, B)));
        put('M', 1.40, join(box(0, 0, S - 0.02, H), box(1.40 - S + 0.02, 0, 1.40, H), poly(0, H, 0.36, H, 0.70, 1.20, 1.04, H, 1.40, H, 0.86, 0.62, 0.54, 0.62)));
        put('N', 1.10, join(box(0, 0, S - 0.02, H), box(1.10 - S + 0.02, 0, 1.10, H), poly(0, H, 0.36, H, 1.10, 0, 0.74, 0)));
        put('O', W, ring(0, W));
        put('P', W, minus(join(box(0, 0, S, H), plate(0, 0.62, W, H, 0, CUT, CUT, 0)), hole(S, 0.62 + B, W - S, H - B, false, true)));
        put('Q', W, join(ring(0, W), poly(0.48, 0.58, 0.80, 0.58, 1.14, -0.16, 0.82, -0.16)));
        put('R', 1.08, minus(join(box(0, 0, S, H), plate(0, 0.72, W, H, 0, CUT, CUT, 0), meet(bar(0.44, 1.10, 0.90, -0.10, 0.185), box(0, 0, 2, 1.0))), hole(S, 0.72 + B - 0.02, W - S, H - B, false, true)));
        put('S', W, minus(plate(0, 0, W, H, CUT, CUT, CUT, CUT), hole(S, B, W - S, m - B / 2, true, true), hole(S, m + B / 2, W - S, H - B, true, true),
                box(-1, 0.60, S + IN, m - B / 2), box(W - S - IN, m + B / 2, 3, 1.42), corner(0, m - B / 2, 0.18, 1, 1), corner(W, m + B / 2, 0.18, -1, -1)));
        put('T', 1.00, join(box(0.50 - S / 2, 0, 0.50 + S / 2, H), box(0, H - B, 1.00, H)));
        put('U', W, minus(plate(0, 0, W, H, 0, 0, CUT, CUT), hole(S, B, W - S, 3, true, true)));
        put('V', 1.12, meet(box(0, 0, 1.12, H), join(poly(0, H, 0.38, H, 0.74, 0, 0.36, 0), poly(1.12, H, 0.74, H, 0.38, 0, 0.76, 0))));
        put('W', 1.52, join(poly(0, H, 0.35, H, 0.50, 0, 0.17, 0), poly(1.52, H, 1.17, H, 1.02, 0, 1.35, 0), poly(0.17, 0, 0.50, 0, 0.88, 1.40, 0.64, 1.40), poly(1.35, 0, 1.02, 0, 0.64, 1.40, 0.88, 1.40)));
        put('X', 1.14, meet(box(0, 0, 1.14, H), join(bar(0.10, 2.20, 1.04, -0.20, 0.180), bar(1.04, 2.20, 0.10, -0.20, 0.180))));
        put('Y', 1.14, join(box(0.57 - S / 2, 0, 0.57 + S / 2, 0.86), poly(0, H, 0.38, H, 0.75, 0.86, 0.57 - S / 2, 0.70), poly(1.14, H, 0.76, H, 0.39, 0.86, 0.57 + S / 2, 0.70)));
        put('Z', 0.98, join(box(0, 0, 0.98, B), box(0, H - B, 0.98, H), poly(0, B - 0.01, 0.40, B - 0.01, 0.98, H - B + 0.01, 0.58, H - B + 0.01)));
    }

    private static void digits() {
        double m = 1.02;
        put('0', W, ring(0, W));
        put('1', 0.68, join(box(0.68 - S, 0, 0.68, H), poly(0, 1.40, 0, 1.72, 0.68 - S, H, 0.40, H, 0.40, 1.60)));
        put('2', W, join(minus(plate(0, m - 0.40, W, H, CUT, CUT, 0, 0), hole(S, 0, W - S, H - B, true, true), box(-1, 0, S + 0.01, 1.42), box(-1, 0, 3, 1.24)),
                box(0, 0, W, B), poly(0, B - 0.01, 0, 0.44, W - S, 1.25, W, 1.25, W, 1.06, 0.42, B - 0.01)));
        put('3', W, minus(plate(0, 0, W, H, CUT, CUT, CUT, CUT), hole(S, B, W - S, m - B / 2, true, true), hole(S, m + B / 2, W - S, H - B, true, true),
                box(-1, 0.58, S + IN, 1.44), poly(W, m + 0.13, W - 0.13, m, W, m - 0.13)));
        put('4', 1.10, minus(join(box(0.52, 0, 0.52 + S, H), box(0, 0.42, 1.10, 0.42 + B), poly(0, 0.42, 0, 0.84, 0.44, H, 0.80, H, 0.80, 0.42)), poly(0.34, 0.74, 0.52, 0.74, 0.52, 1.28)));
        put('5', W, minus(join(plate(0, 0, W, 1.32, 0, CUT, CUT, CUT), box(0, 1.0, S, H), box(0, H - B, 0.98, H)), hole(S, B, W - S, 1.32 - B, false, true), box(-1, 0.56, S + 0.01, 0.80)));
        put('6', W, minus(plate(0, 0, W, H, CUT, CUT, CUT, CUT), hole(S, B, W - S, 1.24 - B + 0.04, true, true), hole(S, 1.24, W - S, H - B, true, true), box(W - S - IN, 1.24, 3, 1.46), corner(W, 1.24, 0.20, -1, -1)));
        put('7', 0.98, join(box(0, H - B, 0.98, H), poly(0.60, H - B + 0.01, 0.98, H - B + 0.01, 0.54, 0, 0.14, 0)));
        put('8', W, minus(plate(0, 0, W, H, CUT, CUT, CUT, CUT), hole(S, B, W - S, m - B / 2, true, true), hole(S, m + B / 2, W - S, H - B, true, true),
                poly(W, m + 0.13, W - 0.13, m, W, m - 0.13), poly(0, m + 0.13, 0.13, m, 0, m - 0.13)));
        Area nine = new Area(GLYPHS.get((int) '6').shape);
        nine.transform(new AffineTransform(-1, 0, 0, -1, W, H));
        put('9', W, nine);
    }

    private static void signs() {
        double dot = 0.38;
        put(' ', 0.42, new Area());
        put(0xA0, 0.42, new Area());
        put('.', dot, box(0, 0, dot, dot));
        put(':', dot, join(box(0, 0.24, dot, 0.24 + dot), box(0, 1.18, dot, 1.18 + dot)));
        Area comma = join(box(0, 0, dot, dot), poly(0.06, 0.01, dot, 0.01, 0.20, -0.36, 0, -0.36));
        put(',', dot, comma);
        put(';', dot, join(comma, box(0, 1.0, dot, 1.0 + dot)));
        put('!', dot, join(box(0, 0, dot, dot), poly(0, H, dot, H, dot - 0.06, 0.56, 0.06, 0.56)));
        put('?', W, join(minus(plate(0, 0.90, W, H, CUT, CUT, CUT, 0), hole(S, 0, W - S, H - B, true, true), box(-1, 0, S + 0.01, 1.42), box(-1, 0, 0.34, 1.42), box(0.33, 0, W - S, 0.90)),
                box(0.33, 0.56, 0.33 + S, 1.22), box(0.32, 0, 0.32 + dot, dot)));
        Area tick = poly(0.05, 1.36, 0, H, 0.32, H, 0.27, 1.36), curl = poly(0, 1.34, 0.08, H, 0.40, H, 0.22, 1.34);
        put('\'', 0.32, tick);
        put('\u2019', 0.40, curl);
        put('\u2018', 0.40, turned(curl, 0.40, 1.67));
        put('"', 0.80, join(tick, moved(tick, 0.48, 0)));
        put('\u201D', 0.92, join(curl, moved(curl, 0.52, 0)));
        put('\u201C', 0.92, join(turned(curl, 0.40, 1.67), moved(turned(curl, 0.40, 1.67), 0.52, 0)));
        put('(', 0.60, minus(plate(0, -0.14, 1.2, 2.14, 0.40, 0, 0, 0.40), plate(S, 0.12, 1.4, 1.88, 0.24, 0, 0, 0.24), box(0.60, -1, 3, 3)));
        put(')', 0.60, turned(GLYPHS.get((int) '(').shape, 0.60, 1.0));
        put('[', 0.60, minus(box(0, -0.14, 0.60, 2.14), box(S, 0.12, 1, 1.88)));
        put(']', 0.60, turned(GLYPHS.get((int) '[').shape, 0.60, 1.0));
        put('-', 0.62, box(0, 0.85, 0.62, 1.17));
        put('\u2010', 0.62, box(0, 0.85, 0.62, 1.17));
        put('\u2212', 0.76, box(0, 0.85, 0.76, 1.17));
        put('\u2013', 0.90, box(0, 0.85, 0.90, 1.17));
        put('\u2014', 1.40, box(0, 0.85, 1.40, 1.17));
        put('+', 0.98, join(box(0, 0.85, 0.98, 1.17), box(0.33, 0.52, 0.65, 1.50)));
        put('=', 0.90, join(box(0, 0.58, 0.90, 0.88), box(0, 1.14, 0.90, 1.44)));
        put('\u00D7', 0.98, meet(box(0, 0.52, 0.98, 1.50), join(bar(-0.1, 0.42, 1.08, 1.60, 0.16), bar(-0.1, 1.60, 1.08, 0.42, 0.16))));
        put('<', 0.90, poly(0, 0.88, 0, 1.14, 0.90, 1.60, 0.90, 1.24, 0.42, 1.01, 0.90, 0.78, 0.90, 0.42));
        put('>', 0.90, turned(GLYPHS.get((int) '<').shape, 0.90, 1.01));
        put('/', 0.86, poly(0, -0.10, 0.34, -0.10, 0.86, 2.10, 0.52, 2.10));
        put('\\', 0.86, poly(0.86, -0.10, 0.52, -0.10, 0, 2.10, 0.34, 2.10));
        put('|', 0.26, box(0, -0.20, 0.26, 2.20));
        put('_', W, box(0, -0.34, W, -0.08));
        put('*', 0.80, moved(join(box(0.27, 0, 0.53, 0.80), bar(0.05, 0.20, 0.75, 0.60, 0.12), bar(0.05, 0.60, 0.75, 0.20, 0.12)), 0, 1.20));
        put('#', 1.20, join(poly(0.16, 0, 0.42, 0, 0.58, H, 0.32, H), poly(0.62, 0, 0.88, 0, 1.04, H, 0.78, H), box(0, 0.50, 1.12, 0.76), box(0.08, 1.24, 1.20, 1.50)));
        Area ring = minus(plate(0, 1.06, 0.66, H, 0.16, 0.16, 0.16, 0.16), box(0.24, 1.28, 0.42, 1.78));
        put('%', 1.62, join(ring, moved(ring, 0.96, -1.06), poly(0.36, 0, 0.62, 0, 1.26, H, 1.00, H)));
        put('\u00B0', 0.58, minus(plate(0, 1.42, 0.58, H, 0.15, 0.15, 0.15, 0.15), box(0.20, 1.61, 0.38, 1.81)));
        GLYPHS.put(0xBA, GLYPHS.get(0xB0)); // first, second, third
        put('\u00B7', dot, box(0, 0.82, dot, 0.82 + dot));
        put('\u2026', 1.50, join(box(0, 0, dot, dot), box(0.56, 0, 0.56 + dot, dot), box(1.12, 0, 1.12 + dot, dot)));
    }

    /** The letters of Italian and of its neighbours: nothing else is ever written in this. */
    private static void accents() {
        Area grave = poly(-0.30, 2.50, 0.06, 2.50, 0.24, 2.14, -0.04, 2.14), acute = mirrored(grave);
        Area hat = poly(-0.38, 2.14, -0.14, 2.50, 0.14, 2.50, 0.38, 2.14, 0.10, 2.14, 0, 2.28, -0.10, 2.14);
        Area dots = join(box(-0.38, 2.16, -0.08, 2.46), box(0.08, 2.16, 0.38, 2.46));
        Area wave = poly(-0.42, 2.14, -0.42, 2.34, -0.24, 2.48, -0.06, 2.48, 0.14, 2.34, 0.22, 2.48, 0.42, 2.48, 0.42, 2.28, 0.24, 2.14, 0.06, 2.14, -0.14, 2.28, -0.22, 2.14);
        over("AEIOU", "ÀÈÌÒÙ", grave);
        over("AEIOU", "ÁÉÍÓÚ", acute);
        over("AEIOU", "ÂÊÎÔÛ", hat);
        over("AEIOU", "ÄËÏÖÜ", dots);
        over("ANO", "ÃÑÕ", wave);
        over("C", "Ç", join(box(-0.12, -0.20, 0.12, 0.04), box(-0.20, -0.42, 0.12, -0.18)));
    }

    private static void over(String plain, String accented, Area accent) {
        for (int i = 0; i < plain.length(); i++) {
            Glyph under = GLYPHS.get((int) plain.charAt(i));
            Glyph both = new Glyph(join(under.shape, moved(accent, under.width / 2, 0)), under.width);
            GLYPHS.put((int) accented.charAt(i), both);
            GLYPHS.put((int) Character.toLowerCase(accented.charAt(i)), both);
        }
    }

    // ---- The shears ----------------------------------------------------------------------------

    private static void put(int c, double width, Area shape) {
        GLYPHS.put(c, new Glyph(shape, width));
    }

    private static Area poly(double... xy) {
        Path2D path = new Path2D.Double();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) {
            path.lineTo(xy[i], xy[i + 1]);
        }
        path.closePath();
        return new Area(path);
    }

    private static Area box(double x0, double y0, double x1, double y1) {
        return new Area(new Rectangle2D.Double(x0, y0, x1 - x0, y1 - y0));
    }

    /** A rectangle with its corners cut: the one at the top left, then clockwise. */
    private static Area plate(double x0, double y0, double x1, double y1, double tl, double tr, double br, double bl) {
        return poly(x0, y0 + bl, x0, y1 - tl, x0 + tl, y1, x1 - tr, y1, x1, y1 - tr, x1, y0 + br, x1 - br, y0, x0 + bl, y0);
    }

    /** What is inside a letter: its corners are cut less, and only on the sides that are bent. */
    private static Area hole(double x0, double y0, double x1, double y1, boolean left, boolean right) {
        double l = left ? IN : 0, r = right ? IN : 0;
        return plate(x0, y0, x1, y1, l, r, r, l);
    }

    private static Area ring(double x0, double x1) {
        return minus(plate(x0, 0, x1, H, CUT, CUT, CUT, CUT), hole(x0 + S, B, x1 - S, H - B, true, true));
    }

    /** What to take off a corner that is at that point, with the metal towards x and y. */
    private static Area corner(double x, double y, double cut, int towardsX, int towardsY) {
        return cut == 0 ? new Area() : poly(x, y, x + cut * towardsX, y, x, y + cut * towardsY);
    }

    /** A straight strip from one point to another, that thick across: half of it on each side. */
    private static Area bar(double x0, double y0, double x1, double y1, double half) {
        double length = Math.hypot(x1 - x0, y1 - y0), x = -(y1 - y0) / length * half, y = (x1 - x0) / length * half;
        return poly(x0 + x, y0 + y, x1 + x, y1 + y, x1 - x, y1 - y, x0 - x, y0 - y);
    }

    private static Area join(Area... parts) {
        Area all = new Area();
        for (Area part : parts) {
            all.add(part);
        }
        return all;
    }

    private static Area minus(Area from, Area... parts) {
        Area left = new Area(from);
        for (Area part : parts) {
            left.subtract(part);
        }
        return left;
    }

    private static Area meet(Area a, Area b) {
        Area both = new Area(a);
        both.intersect(b);
        return both;
    }

    private static Area moved(Area a, double x, double y) {
        return a.createTransformedArea(AffineTransform.getTranslateInstance(x, y));
    }

    private static Area mirrored(Area a) {
        return a.createTransformedArea(AffineTransform.getScaleInstance(-1, 1));
    }

    /** Upside down, about the middle of its width and that height. */
    private static Area turned(Area a, double width, double middle) {
        return a.createTransformedArea(new AffineTransform(-1, 0, 0, -1, width, 2 * middle));
    }

    // ---- The font file -------------------------------------------------------------------------

    private static int units(double drawn) {
        return (int) Math.round(drawn * UNIT);
    }

    /** The contours of a shape, in the units of the font, with nothing but corners in them. */
    private static List<List<int[]>> contours(Area shape) {
        List<List<int[]>> contours = new ArrayList<>();
        double[] at = new double[6];
        for (PathIterator i = shape.getPathIterator(null); !i.isDone(); i.next()) {
            int kind = i.currentSegment(at);
            if (kind == PathIterator.SEG_MOVETO) {
                contours.add(new ArrayList<>());
            }
            if (kind != PathIterator.SEG_CLOSE) {
                contours.getLast().add(new int[]{units(at[0]), units(at[1])});
            }
        }
        long largest = 0;
        for (List<int[]> contour : contours) {
            // Rounding makes points that are the same as the one before, or on the way to the next.
            boolean again = true;
            while (again && contour.size() > 2) {
                again = false;
                for (int k = 0; k < contour.size() && !again; k++) {
                    int[] a = contour.get((k + contour.size() - 1) % contour.size()), b = contour.get(k), c = contour.get((k + 1) % contour.size());
                    long turn = (long) (b[0] - a[0]) * (c[1] - b[1]) - (long) (b[1] - a[1]) * (c[0] - b[0]);
                    double long1 = Math.hypot(b[0] - a[0], b[1] - a[1]), long2 = Math.hypot(c[0] - b[0], c[1] - b[1]);
                    if (long1 == 0 || Math.abs(turn) <= 0.8 * Math.max(long1, long2) && long1 + long2 > 0) {
                        contour.remove(k);
                        again = true;
                    }
                }
            }
            long area = area(contour);
            largest = Math.abs(area) > Math.abs(largest) ? area : largest;
        }
        contours.removeIf(contour -> contour.size() < 3);
        // What is outside goes clockwise and what is cut out of it goes the other way.
        return largest <= 0 ? contours : contours.stream().map(List::reversed).toList();
    }

    private static long area(List<int[]> contour) {
        long twice = 0;
        for (int i = 0; i < contour.size(); i++) {
            int[] a = contour.get(i), b = contour.get((i + 1) % contour.size());
            twice += (long) a[0] * b[1] - (long) b[0] * a[1];
        }
        return twice;
    }

    private static byte[] font() throws IOException {
        List<Integer> codes = new ArrayList<>(GLYPHS.keySet());
        List<Glyph> glyphs = new ArrayList<>();
        glyphs.add(new Glyph(minus(box(0, 0, 0.9, H), box(0.12, 0.12, 0.78, H - 0.12)), 0.9)); // for what is not in it
        for (int code : codes) {
            if (!glyphs.contains(GLYPHS.get(code))) {
                glyphs.add(GLYPHS.get(code));
            }
        }

        ByteArrayOutputStream glyf = new ByteArrayOutputStream(), loca = new ByteArrayOutputStream(), hmtx = new ByteArrayOutputStream();
        int points = 0, most = 0, widest = 0, total = 0;
        int[] all = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (Glyph glyph : glyphs) {
            write(loca, 4, glyf.size());
            List<List<int[]>> contours = contours(moved(glyph.shape, GAP / 2, 0));
            int[] box = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
            for (int[] p : contours.stream().flatMap(List::stream).toList()) {
                box = new int[]{Math.min(box[0], p[0]), Math.min(box[1], p[1]), Math.max(box[2], p[0]), Math.max(box[3], p[1])};
            }
            int advance = units(glyph.width + GAP);
            write(hmtx, 2, advance, contours.isEmpty() ? 0 : box[0]);
            widest = Math.max(widest, advance);
            total += advance;
            if (contours.isEmpty()) {
                continue;
            }
            all = new int[]{Math.min(all[0], box[0]), Math.min(all[1], box[1]), Math.max(all[2], box[2]), Math.max(all[3], box[3])};
            write(glyf, 2, contours.size(), box[0], box[1], box[2], box[3]);
            int last = -1;
            for (List<int[]> contour : contours) {
                last += contour.size();
                write(glyf, 2, last);
            }
            points = Math.max(points, last + 1);
            most = Math.max(most, contours.size());
            write(glyf, 2, 0);
            for (int i = 0; i <= last; i++) {
                write(glyf, 1, 1); // a corner, its x and its y in two bytes each
            }
            for (int axis = 0; axis < 2; axis++) {
                int from = 0;
                for (int[] p : contours.stream().flatMap(List::stream).toList()) {
                    write(glyf, 2, p[axis] - from);
                    from = p[axis];
                }
            }
            while (glyf.size() % 4 != 0) {
                glyf.write(0);
            }
        }
        write(loca, 4, glyf.size());

        Map<String, byte[]> tables = new TreeMap<>();
        tables.put("glyf", glyf.toByteArray());
        tables.put("loca", loca.toByteArray());
        tables.put("hmtx", hmtx.toByteArray());
        tables.put("cmap", cmap(codes, glyphs));
        tables.put("name", name());
        ByteArrayOutputStream head = new ByteArrayOutputStream();
        write(head, 4, 0x00010000, 0x00010000, 0, 0x5F0F3CF5);
        write(head, 2, 0b1011, EM);
        write(head, 4, 0, 0, 0, 0); // when it was made is left out, so that it comes out the same every time
        write(head, 2, all[0], all[1], all[2], all[3], 0, 8, 2, 1, 0);
        tables.put("head", head.toByteArray());
        ByteArrayOutputStream hhea = new ByteArrayOutputStream();
        write(hhea, 4, 0x00010000);
        write(hhea, 2, ASCENT, -DESCENT, 0, widest, all[0], 0, all[2], 1, 0, 0, 0, 0, 0, 0, 0, glyphs.size());
        tables.put("hhea", hhea.toByteArray());
        ByteArrayOutputStream maxp = new ByteArrayOutputStream();
        write(maxp, 4, 0x00010000);
        write(maxp, 2, glyphs.size(), points, most, 0, 0, 2, 0, 0, 0, 0, 0, 0, 0);
        tables.put("maxp", maxp.toByteArray());
        ByteArrayOutputStream os2 = new ByteArrayOutputStream();
        write(os2, 2, 4, total / glyphs.size(), 400, 5, 0, 650, 600, 0, 75, 650, 600, 0, 350, 50, 430, 0);
        write(os2, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
        write(os2, 4, 1, 0, 0, 0);
        os2.write("GTWD".getBytes(StandardCharsets.US_ASCII));
        write(os2, 2, 0x40, codes.getFirst(), codes.getLast(), ASCENT, -DESCENT, 0, ASCENT, DESCENT);
        write(os2, 4, 1, 0);
        write(os2, 2, units(H), units(H), 0, ' ', 1);
        tables.put("OS/2", os2.toByteArray());
        ByteArrayOutputStream post = new ByteArrayOutputStream();
        write(post, 4, 0x00030000, 0);
        write(post, 2, -100, 50);
        write(post, 4, 0, 0, 0, 0, 0);
        tables.put("post", post.toByteArray());
        return assembled(tables);
    }

    private static byte[] cmap(List<Integer> codes, List<Glyph> glyphs) throws IOException {
        // One segment for each character: a few bytes more, and nothing to get wrong.
        int segments = codes.size() + 1, power = Integer.highestOneBit(segments);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(out, 2, 0, 1, 3, 1);
        write(out, 4, 12);
        write(out, 2, 4, 16 + 8 * segments, 0, 2 * segments, 2 * power, Integer.numberOfTrailingZeros(power), 2 * (segments - power));
        for (int code : codes) {
            write(out, 2, code);
        }
        write(out, 2, 0xFFFF, 0);
        for (int code : codes) {
            write(out, 2, code);
        }
        write(out, 2, 0xFFFF);
        for (int code : codes) {
            write(out, 2, glyphs.indexOf(GLYPHS.get(code)) - code);
        }
        write(out, 2, 1);
        for (int i = 0; i < segments; i++) {
            write(out, 2, 0);
        }
        return out.toByteArray();
    }

    private static byte[] name() throws IOException {
        Map<Integer, String> names = new TreeMap<>(Map.of(1, "Lamiera", 2, "Regular", 3, "Lamiera Regular 1.0", 4, "Lamiera", 5, "Version 1.0", 6, "Lamiera-Regular"));
        ByteArrayOutputStream records = new ByteArrayOutputStream(), text = new ByteArrayOutputStream();
        for (Map.Entry<Integer, String> entry : names.entrySet()) {
            byte[] value = entry.getValue().getBytes(StandardCharsets.UTF_16BE);
            write(records, 2, 3, 1, 0x409, entry.getKey(), value.length, text.size());
            text.write(value);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        write(out, 2, 0, names.size(), 6 + records.size());
        out.write(records.toByteArray());
        out.write(text.toByteArray());
        return out.toByteArray();
    }

    private static byte[] assembled(Map<String, byte[]> tables) throws IOException {
        int count = tables.size(), power = Integer.highestOneBit(count), offset = 12 + 16 * count, headAt = 0;
        ByteArrayOutputStream out = new ByteArrayOutputStream(), body = new ByteArrayOutputStream();
        write(out, 4, 0x00010000);
        write(out, 2, count, 16 * power, Integer.numberOfTrailingZeros(power), 16 * (count - power));
        for (Map.Entry<String, byte[]> table : tables.entrySet()) {
            headAt = table.getKey().equals("head") ? offset + body.size() : headAt;
            out.write(table.getKey().getBytes(StandardCharsets.US_ASCII));
            write(out, 4, sum(table.getValue()), offset + body.size(), table.getValue().length);
            body.write(table.getValue());
            while (body.size() % 4 != 0) {
                body.write(0);
            }
        }
        out.write(body.toByteArray());
        byte[] file = out.toByteArray();
        int adjustment = 0xB1B0AFBA - sum(file);
        for (int i = 0; i < 4; i++) {
            file[headAt + 8 + i] = (byte) (adjustment >> 24 - 8 * i);
        }
        return file;
    }

    private static int sum(byte[] table) {
        int sum = 0;
        for (int i = 0; i < table.length; i++) {
            sum += (table[i] & 255) << 24 - 8 * (i % 4);
        }
        return sum;
    }

    /** Writes whole numbers, each in that many bytes. */
    private static void write(ByteArrayOutputStream out, int bytes, int... values) throws IOException {
        DataOutputStream data = new DataOutputStream(out);
        for (int value : values) {
            switch (bytes) {
                case 1 -> data.writeByte(value);
                case 2 -> data.writeShort(value);
                default -> data.writeInt(value);
            }
        }
    }
}
