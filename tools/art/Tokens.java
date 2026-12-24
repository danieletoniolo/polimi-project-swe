import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Draws what stands on the modules: the four goods, the crew, the two aliens and a charge.
 *
 * They were a flat square, a line icon and a gem from an icon site, on top of painted machinery.
 * These are drawn the way the machinery is: an ink outline, one light from the upper left, a hot
 * highlight and a coloured shade.
 *
 *   java tools/art/Tokens.java src/main/resources/image/misc
 */
public class Tokens {
    private static final int SIZE = 192, OVER = 4;
    private static final Color INK = new Color(0x120C1C);

    private interface Drawing {
        void on(Graphics2D g);
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        out.mkdirs();
        save(out, "redCargo", g -> crate(g, 0xF0392B, true));
        save(out, "yellowCargo", g -> crate(g, 0xF6B91C, false));
        save(out, "greenCargo", g -> crate(g, 0x35B442, false));
        save(out, "blueCargo", g -> crate(g, 0x2F86E8, false));
        save(out, "human", Tokens::human);
        save(out, "purpleAlien", g -> alien(g, 0xC23BD0, true));
        save(out, "brownAlien", g -> alien(g, 0xC98438, false));
        save(out, "energy", g -> charge(g, true));
        save(out, "energySpent", g -> charge(g, false));
        save(out, "coin", Tokens::coin);
        save(out, "firepower", Tokens::firepower);
        save(out, "thrust", Tokens::thrust);
        System.out.println("tokens in " + out);
    }

    private static void save(File dir, String name, Drawing drawing) throws Exception {
        BufferedImage big = new BufferedImage(SIZE * OVER, SIZE * OVER, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = big.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(SIZE * OVER / 100.0, SIZE * OVER / 100.0);
        drawing.on(g);
        g.dispose();
        BufferedImage half = big;
        for (int s = SIZE * OVER / 2; s >= SIZE; s /= 2) {
            BufferedImage next = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
            Graphics2D n = next.createGraphics();
            n.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            n.drawImage(half, 0, 0, s, s, null);
            n.dispose();
            half = next;
        }
        ImageIO.write(half, "png", new File(dir, name + ".png"));
    }

    static Color mix(int rgb, int with, double t) {
        int r = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            r |= (int) ((rgb >> shift & 255) * (1 - t) + (with >> shift & 255) * t) << shift;
        }
        return new Color(r);
    }

    private static void inked(Graphics2D g, Shape shape, Paint paint, float ink) {
        g.setPaint(paint);
        g.fill(shape);
        g.setColor(INK);
        g.setStroke(new BasicStroke(ink, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }

    private static Path2D poly(double... p) {
        Path2D path = new Path2D.Double();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
        path.closePath();
        return path;
    }

    /** A cargo container seen from a little above, corners bound in metal. */
    private static void crate(Graphics2D g, int c, boolean hazard) {
        Color lit = mix(c, 0xFFFFFF, 0.42), mid = mix(c, 0xFFFFFF, 0.05), low = mix(c, 0x1A0530, 0.40), dark = mix(c, 0x120028, 0.62);
        g.setColor(INK);
        g.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D hull = poly(10, 32, 28, 12, 92, 12, 92, 72, 74, 92, 10, 92);
        g.draw(hull);
        g.fill(hull);
        Path2D top = poly(10, 32, 28, 12, 92, 12, 74, 32), side = poly(74, 32, 92, 12, 92, 72, 74, 92);
        g.setPaint(new GradientPaint(20, 12, mix(c, 0xFFFFFF, 0.72), 80, 34, lit));
        g.fill(top);
        g.setPaint(new GradientPaint(74, 20, low, 92, 90, dark));
        g.fill(side);
        Rectangle2D front = new Rectangle2D.Double(10, 32, 64, 60);
        g.setPaint(new GradientPaint(10, 32, mid, 60, 96, low));
        g.fill(front);
        // Recessed panel
        RoundRectangle2D panel = new RoundRectangle2D.Double(18, 40, 48, 44, 5, 5);
        g.setPaint(new GradientPaint(18, 40, dark, 40, 84, mid));
        g.fill(panel);
        RoundRectangle2D face = new RoundRectangle2D.Double(20.5, 42.5, 45, 41, 4, 4);
        g.setPaint(new GradientPaint(20, 42, mix(c, 0xFFFFFF, 0.18), 60, 84, mix(c, 0x1A0530, 0.22)));
        g.fill(face);
        if (hazard) {
            Shape clip = g.getClip();
            g.clip(face);
            g.setColor(new Color(0x2A0B10));
            for (int x = 6; x < 90; x += 17) g.fill(poly(x, 88, x + 8, 88, x + 26, 58, x + 18, 58));
            g.setClip(clip);
        } else {
            g.setColor(new Color(0, 0, 0, 70));
            for (int x = 31; x < 60; x += 11) g.fill(new RoundRectangle2D.Double(x, 47, 3.4, 32, 3, 3));
        }
        // Metal corners
        Paint steel = new GradientPaint(10, 32, new Color(0xF4F7FF), 74, 92, new Color(0x7D88A8));
        double[][] corners = {{10, 32, 1, 1}, {74, 32, -1, 1}, {10, 92, 1, -1}, {74, 92, -1, -1}};
        for (double[] k : corners) {
            Path2D corner = poly(k[0], k[1], k[0] + 15 * k[2], k[1], k[0] + 15 * k[2], k[1] + 5 * k[3],
                    k[0] + 5 * k[2], k[1] + 5 * k[3], k[0] + 5 * k[2], k[1] + 15 * k[3], k[0], k[1] + 15 * k[3]);
            inked(g, corner, steel, 1.6f);
        }
        g.setColor(new Color(255, 255, 255, 190));
        g.setStroke(new BasicStroke(1.8f));
        g.draw(new Line2D.Double(27, 14.5, 88, 14.5));
        g.setColor(new Color(255, 255, 255, 150));
        g.draw(new Line2D.Double(27, 33, 58, 33));
        g.setColor(INK);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(74, 32, 74, 92));
        g.draw(new Line2D.Double(74, 32, 92, 12));
        g.draw(new Line2D.Double(10, 32, 74, 32));
    }

    /** A trucker: big helmet, small suit, gold visor. */
    private static void human(Graphics2D g) {
        halo(g, new Ellipse2D.Double(20, 6, 60, 56), new RoundRectangle2D.Double(22, 54, 56, 40, 26, 26));
        Paint suit = new GradientPaint(30, 54, Color.WHITE, 66, 96, new Color(0x93A3C6));
        inked(g, new RoundRectangle2D.Double(17, 62, 17, 28, 14, 14), suit, 3.4f);
        inked(g, new RoundRectangle2D.Double(66, 62, 17, 28, 14, 14), new GradientPaint(66, 60, new Color(0xD4DCEF), 84, 92, new Color(0x7887AC)), 3.4f);
        inked(g, new RoundRectangle2D.Double(26, 54, 48, 41, 24, 24), suit, 3.4f);
        inked(g, new RoundRectangle2D.Double(38, 69, 24, 14, 5, 5), new GradientPaint(38, 69, new Color(0xFF9D2E), 38, 83, new Color(0xD8560E)), 2.4f);
        g.setColor(new Color(0xFFF2C9));
        g.fill(new Ellipse2D.Double(42, 73, 5, 5));
        g.setColor(new Color(0x57E37A));
        g.fill(new Ellipse2D.Double(52, 73, 5, 5));
        inked(g, new Ellipse2D.Double(20, 6, 60, 56), new RadialGradientPaint(new Point2D.Double(38, 20), 56,
                new float[]{0, 0.55f, 1}, new Color[]{Color.WHITE, new Color(0xDDE4F4), new Color(0x8492B8)}), 3.6f);
        Shape visor = new RoundRectangle2D.Double(29, 18, 43, 32, 28, 28);
        inked(g, visor, new LinearGradientPaint(30, 18, 66, 52, new float[]{0, 0.45f, 1},
                new Color[]{new Color(0xFFE08A), new Color(0xF08A1D), new Color(0x7B2A12)}), 3.2f);
        Shape clip = g.getClip();
        g.clip(visor);
        g.setColor(new Color(255, 255, 255, 170));
        g.fill(poly(36, 16, 46, 16, 35, 40, 27, 40));
        g.setColor(new Color(255, 255, 255, 90));
        g.fill(poly(50, 16, 54, 16, 43, 42, 39, 42));
        g.setClip(clip);
    }

    /** The gunner is tall-headed and purple, the engineer squat and brown, with eyes on stalks. */
    private static void alien(Graphics2D g, int c, boolean gunner) {
        Color lit = mix(c, 0xFFFFFF, 0.55), mid = mix(c, 0xFFFFFF, 0.05), low = mix(c, 0x14001F, 0.55);
        Shape head;
        if (gunner) {
            Path2D p = new Path2D.Double();
            p.moveTo(50, 5);
            p.curveTo(84, 5, 88, 40, 68, 60);
            p.curveTo(62, 67, 38, 67, 32, 60);
            p.curveTo(12, 40, 16, 5, 50, 5);
            head = p;
        } else {
            head = new RoundRectangle2D.Double(17, 26, 66, 42, 40, 40);
        }
        Shape body = new RoundRectangle2D.Double(26, 58, 48, 37, 24, 24);
        halo(g, head, body);
        if (!gunner) {
            for (int s = -1; s <= 1; s += 2) {
                Path2D stalk = poly(50 + s * 12, 34, 50 + s * 20, 14, 50 + s * 27, 14, 50 + s * 22, 36);
                g.setColor(INK);
                g.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(stalk);
                g.setColor(mid);
                g.fill(stalk);
            }
        }
        inked(g, body, new GradientPaint(30, 58, mix(0x6B7698, 0xFFFFFF, 0.35), 68, 96, new Color(0x333B5C)), 3.4f);
        inked(g, new RoundRectangle2D.Double(34, 62, 32, 8, 6, 6), new GradientPaint(34, 62, lit, 60, 72, low), 2.2f);
        inked(g, head, new RadialGradientPaint(new Point2D.Double(38, 22), 62, new float[]{0, 0.42f, 1}, new Color[]{lit, mid, low}), 3.6f);
        for (int s = -1; s <= 1; s += 2) {
            Shape eye;
            if (gunner) {
                AffineTransform turn = AffineTransform.getRotateInstance(s * 0.42, 50 + s * 15, 38);
                eye = turn.createTransformedShape(new Ellipse2D.Double(50 + s * 15 - 9, 26, 18, 24));
                inked(g, eye, new GradientPaint(40, 26, new Color(0x2B1740), 56, 52, new Color(0x0A0412)), 2.2f);
                g.setColor(new Color(255, 255, 255, 235));
                g.fill(new Ellipse2D.Double(50 + s * 15 - 6, 30, 6.5, 8));
                g.setColor(new Color(0xE79BFF));
                g.fill(new Ellipse2D.Double(50 + s * 15 + 1, 42, 4, 4));
            } else {
                eye = new Ellipse2D.Double(50 + s * 22 - 11, 4, 22, 22);
                inked(g, eye, new RadialGradientPaint(new Point2D.Double(50 + s * 22 - 3, 10), 18, new float[]{0, 1}, new Color[]{Color.WHITE, new Color(0xD9C9A0)}), 3f);
                g.setColor(INK);
                g.fill(new Ellipse2D.Double(50 + s * 20 - 4.5, 10, 10, 11));
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(50 + s * 20 - 3, 11, 4, 4));
            }
        }
        g.setColor(INK);
        g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(gunner ? new QuadCurve2D.Double(43, 56, 50, 60, 57, 56) : new QuadCurve2D.Double(33, 50, 50, 64, 67, 50));
        g.setColor(new Color(255, 255, 255, 120));
        g.fill(gunner ? new Ellipse2D.Double(30, 11, 16, 9) : new Ellipse2D.Double(26, 31, 20, 7));
    }

    /** One cell of a battery. Spent, it is the same cell with nothing in it. */
    private static void charge(Graphics2D g, boolean full) {
        Shape can = new RoundRectangle2D.Double(24, 14, 52, 80, 18, 18);
        halo(g, can, new RoundRectangle2D.Double(38, 5, 24, 14, 6, 6));
        inked(g, new RoundRectangle2D.Double(38, 5, 24, 14, 6, 6), new GradientPaint(38, 5, new Color(0xF0F4FF), 62, 18, new Color(0x7D88A8)), 3.2f);
        Color a = full ? new Color(0xC9FF9A) : new Color(0x4A5170), b = full ? new Color(0x35D22F) : new Color(0x282D46), c = full ? new Color(0x0B6B1D) : new Color(0x161A2C);
        inked(g, can, new LinearGradientPaint(24, 0, 76, 0, new float[]{0, 0.3f, 1}, new Color[]{b, a, c}), 3.6f);
        Paint cap = new LinearGradientPaint(24, 0, 76, 0, new float[]{0, 0.3f, 1}, full
                ? new Color[]{new Color(0xF0890F), new Color(0xFFD071), new Color(0x9A4A05)}
                : new Color[]{new Color(0x59607C), new Color(0x8A91AD), new Color(0x2E334B)});
        inked(g, new RoundRectangle2D.Double(24, 14, 52, 17, 14, 14), cap, 3f);
        inked(g, new RoundRectangle2D.Double(24, 78, 52, 16, 14, 14), cap, 3f);
        if (full) {
            inked(g, poly(56, 34, 36, 57, 48, 57, 43, 76, 65, 51, 52, 51), new GradientPaint(40, 34, Color.WHITE, 60, 76, new Color(0xFFF07A)), 2.4f);
        }
        g.setColor(new Color(255, 255, 255, full ? 150 : 50));
        g.fill(new RoundRectangle2D.Double(33, 20, 6, 68, 6, 6));
    }

    /** Galactic credits. */
    private static void coin(Graphics2D g) {
        Shape rim = new Ellipse2D.Double(8, 8, 84, 84);
        halo(g, rim);
        inked(g, rim, new GradientPaint(20, 8, new Color(0xFFF3A6), 76, 92, new Color(0xC26E08)), 3.4f);
        Shape face = new Ellipse2D.Double(19, 19, 62, 62);
        inked(g, face, new GradientPaint(24, 19, new Color(0xF2A30F), 70, 84, new Color(0xFFD94D)), 2.4f);
        g.setColor(new Color(0x7A3C04));
        g.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(36, 35, 30, 30, 50, 260, Arc2D.OPEN));
        g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(50, 27, 50, 73));
        g.setColor(new Color(255, 255, 255, 190));
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Arc2D.Double(13.5, 13.5, 73, 73, 100, 55, Arc2D.OPEN));
    }

    /** The cannon the tiles carry, boiled down to its spike. */
    private static void firepower(Graphics2D g) {
        Shape spike = poly(50, 6, 66, 60, 34, 60), base = new RoundRectangle2D.Double(20, 56, 60, 37, 16, 16);
        halo(g, spike, base);
        inked(g, spike, new GradientPaint(38, 10, new Color(0xFF9BF2), 64, 60, new Color(0xB01596)), 3.4f);
        g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(INK);
        g.draw(new Line2D.Double(41, 38, 57, 30));
        g.draw(new Line2D.Double(37, 53, 61, 43));
        inked(g, new Ellipse2D.Double(43, 2, 14, 14), new Color(0xFFD23A), 3f);
        inked(g, base, new GradientPaint(24, 56, new Color(0xE05BD8), 76, 93, new Color(0x6A1070)), 3.4f);
        inked(g, new RoundRectangle2D.Double(33, 65, 34, 15, 9, 9), new GradientPaint(33, 65, new Color(0xF4F7FF), 66, 80, new Color(0x7D88A8)), 2.6f);
    }

    /** A nozzle, lit. */
    private static void thrust(Graphics2D g) {
        Path2D flame = new Path2D.Double();
        flame.moveTo(32, 52);
        flame.curveTo(22, 72, 40, 76, 50, 97);
        flame.curveTo(60, 76, 78, 72, 68, 52);
        flame.closePath();
        Shape bell = poly(36, 26, 64, 26, 78, 58, 22, 58), neck = new RoundRectangle2D.Double(32, 7, 36, 22, 10, 10);
        halo(g, flame, bell, neck);
        inked(g, flame, new GradientPaint(50, 52, new Color(0xFFF6B0), 50, 97, new Color(0xFF4A12)), 3.2f);
        inked(g, bell, new LinearGradientPaint(22, 0, 78, 0, new float[]{0, 0.35f, 1}, new Color[]{new Color(0xC27A22), new Color(0xFFD98A), new Color(0x7A3E0A)}), 3.4f);
        inked(g, neck, new GradientPaint(32, 7, new Color(0xF4F7FF), 68, 29, new Color(0x7D88A8)), 3.4f);
    }

    /** The ink runs thicker around the whole figure than inside it. */
    private static void halo(Graphics2D g, Shape... parts) {
        g.setColor(INK);
        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (Shape part : parts) g.draw(part);
    }
}
