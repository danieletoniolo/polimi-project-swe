import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Draws what stands on the modules: the four goods, the crew, the two aliens and a charge. And the
 * signs the route explains itself with: what can hit a ship, what stops it, what is worth something.
 *
 * They were a flat square, a line icon and a gem from an icon site, on top of painted machinery.
 * These are drawn the way the machinery is: an ink outline, one light from the upper left, a hot
 * highlight and a coloured shade. Being drawn alike they would also disappear into it, so each is
 * cut out like a sticker, with a pale rim outside the ink.
 *
 *   java tools/art/Tokens.java src/main/resources/image/misc
 */
public class Tokens {
    private static final int SIZE = 192, OVER = 4;
    private static final Color INK = new Color(0x120C1C);
    private static final Color RIM = new Color(0xF2F6FF);

    private interface Drawing {
        void on(Graphics2D g);
    }

    public static void main(String[] args) throws Exception {
        File out = new File(args[0]);
        out.mkdirs();
        save(out, "redCargo", g -> crate(g, 0xFF3A2C, true));
        save(out, "yellowCargo", g -> crate(g, 0xF6B91C, false));
        save(out, "greenCargo", g -> crate(g, 0x34CC3C, false));
        save(out, "blueCargo", g -> crate(g, 0x2394FF, false));
        save(out, "human", Tokens::human);
        save(out, "purpleAlien", g -> alien(g, 0xC23BD0, true));
        save(out, "brownAlien", g -> alien(g, 0xC98438, false));
        save(out, "energy", g -> charge(g, true));
        save(out, "energySpent", g -> charge(g, false));
        save(out, "coin", Tokens::coin);
        save(out, "firepower", Tokens::firepower);
        save(out, "thrust", Tokens::thrust);
        save(out, "meteorSmall", g -> meteor(g, 0.70));
        save(out, "meteorLarge", g -> meteor(g, 1));
        save(out, "fireLight", g -> fire(g, false));
        save(out, "fireHeavy", g -> fire(g, true));
        save(out, "shield", Tokens::shield);
        save(out, "smooth", Tokens::smooth);
        save(out, "flag", Tokens::flag);
        save(out, "star", Tokens::star);
        save(out, "wreck", Tokens::wreck);
        save(out, "never", Tokens::never);
        System.out.println("tokens in " + out);
    }

    private static void save(File dir, String name, Drawing drawing) throws Exception {
        BufferedImage big = new BufferedImage(SIZE * OVER, SIZE * OVER, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = big.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.scale(SIZE * OVER / 100.0, SIZE * OVER / 100.0);
        // The rim takes a little room outside the figure.
        g.translate(50, 50);
        g.scale(0.94, 0.94);
        g.translate(-50, -50);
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
        Color lit = mix(c, 0xFFFFFF, 0.50), mid = mix(c, 0xFFFFFF, 0.16), low = mix(c, 0x1A0530, 0.18), dark = mix(c, 0x120028, 0.48);
        Path2D hull = poly(10, 32, 28, 12, 92, 12, 92, 72, 74, 92, 10, 92);
        halo(g, hull);
        g.setColor(INK);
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
        g.setPaint(new GradientPaint(20, 42, mix(c, 0xFFFFFF, 0.38), 60, 84, mix(c, 0x1A0530, 0.06)));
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
        halo(g, new Ellipse2D.Double(20, 6, 60, 56), new RoundRectangle2D.Double(17, 62, 66, 28, 14, 14), new RoundRectangle2D.Double(26, 54, 48, 41, 24, 24));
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
        if (gunner) {
            halo(g, head, body);
        } else {
            halo(g, head, body, new Ellipse2D.Double(17, 4, 22, 22), new Ellipse2D.Double(61, 4, 22, 22));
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

    /** One cell of a battery, as tall as the bay it stands in. Spent, it is glass with nothing in it. */
    private static void charge(Graphics2D g, boolean full) {
        Shape can = new RoundRectangle2D.Double(31, 11, 38, 84, 16, 16), tip = new RoundRectangle2D.Double(41, 3, 18, 12, 5, 5);
        if (full) {
            halo(g, can, tip);
        } else {
            g.setColor(INK);
            g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(can);
            g.draw(tip);
        }
        inked(g, tip, new GradientPaint(41, 3, new Color(full ? 0xF0F4FF : 0x8A91AD), 59, 15, new Color(full ? 0x7D88A8 : 0x3A4060)), 3f);
        inked(g, can, new LinearGradientPaint(31, 0, 69, 0, new float[]{0, 0.32f, 1}, full
                ? new Color[]{new Color(0x5BF03E), new Color(0xE6FFC2), new Color(0x1FA82C)}
                : new Color[]{new Color(0x1B2038), new Color(0x333A58), new Color(0x0E1122)}), 3.4f);
        Paint cap = new LinearGradientPaint(31, 0, 69, 0, new float[]{0, 0.32f, 1}, full
                ? new Color[]{new Color(0xFF9A1C), new Color(0xFFDD8A), new Color(0xB55A08)}
                : new Color[]{new Color(0x4A5170), new Color(0x7780A0), new Color(0x272C44)});
        inked(g, new RoundRectangle2D.Double(31, 11, 38, 14, 12, 12), cap, 2.8f);
        inked(g, new RoundRectangle2D.Double(31, 82, 38, 13, 12, 12), cap, 2.8f);
        Shape bolt = poly(55, 29, 36, 56, 47, 56, 43, 79, 64, 49, 52, 49);
        if (full) {
            inked(g, bolt, new GradientPaint(40, 29, Color.WHITE, 60, 79, new Color(0xFFF07A)), 3f);
        } else {
            g.setColor(new Color(0x59628A));
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(bolt);
        }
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
        Shape spike = poly(50, 8, 66, 60, 34, 60), base = new RoundRectangle2D.Double(20, 56, 60, 37, 16, 16), tip = new Ellipse2D.Double(43, 4, 14, 14);
        halo(g, spike, base, tip);
        inked(g, spike, new GradientPaint(38, 10, new Color(0xFF9BF2), 64, 60, new Color(0xB01596)), 3.4f);
        g.setStroke(new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(INK);
        g.draw(new Line2D.Double(41, 38, 57, 30));
        g.draw(new Line2D.Double(37, 53, 61, 43));
        inked(g, tip, new Color(0xFFD23A), 3f);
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

    /** A rock on its way down, burning. */
    private static void meteor(Graphics2D g, double size) {
        g.translate(50, 60);
        g.scale(size, size);
        g.translate(-50, -60);
        Path2D tail = new Path2D.Double();
        tail.moveTo(16, 60);
        tail.curveTo(14, 40, 26, 34, 25, 16);
        tail.curveTo(34, 20, 38, 26, 40, 32);
        tail.curveTo(46, 24, 47, 15, 55, 8);
        tail.curveTo(58, 18, 60, 24, 64, 30);
        tail.curveTo(68, 26, 72, 20, 80, 16);
        tail.curveTo(76, 36, 87, 42, 84, 62);
        tail.closePath();
        Path2D rock = poly(20, 60, 27, 41, 45, 33, 66, 37, 81, 52, 82, 72, 68, 90, 46, 94, 27, 83);
        halo(g, tail, rock);
        inked(g, tail, new GradientPaint(50, 4, new Color(0xFF4A12), 50, 58, new Color(0xFFE27A)), 3.2f);
        inked(g, rock, new RadialGradientPaint(new Point2D.Double(40, 50), 56, new float[]{0, 0.5f, 1},
                new Color[]{new Color(0xE0A27A), new Color(0x9A5136), new Color(0x4A1F1C)}), 3.6f);
        for (double[] hole : new double[][]{{38, 56, 13}, {60, 68, 16}, {44, 78, 9}, {65, 48, 8}}) {
            inked(g, new Ellipse2D.Double(hole[0] - hole[2] / 2, hole[1] - hole[2] / 2, hole[2], hole[2] * 0.85),
                    new GradientPaint(0, (float) hole[1] - 6, new Color(0x4A1F1C), 0, (float) hole[1] + 6, new Color(0xB96A48)), 2f);
        }
    }

    /** A shot from somebody else's cannon. */
    private static void fire(Graphics2D g, boolean heavy) {
        double w = heavy ? 1 : 0.62;
        Path2D bolt = new Path2D.Double();
        bolt.moveTo(50, 4);
        bolt.curveTo(50 + 10 * w, 26, 50 + 40 * w, 44, 50 + 34 * w, 68);
        bolt.curveTo(50 + 30 * w, 88, 50 + 14 * w, 96, 50, 96);
        bolt.curveTo(50 - 14 * w, 96, 50 - 30 * w, 88, 50 - 34 * w, 68);
        bolt.curveTo(50 - 40 * w, 44, 50 - 10 * w, 26, 50, 4);
        bolt.closePath();
        halo(g, bolt);
        inked(g, bolt, new GradientPaint(50, 6, new Color(0x8A2BE8), 50, 92, new Color(0xFF6A2A)), 3.4f);
        Shape clip = g.getClip();
        g.clip(bolt);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(50, 72), (float) (34 * w + 6), new float[]{0, 0.45f, 1},
                new Color[]{Color.WHITE, new Color(0xFFE27A), new Color(0xFF, 0xB0, 0x40, 0)}));
        g.fill(new Ellipse2D.Double(50 - 40 * w, 38, 80 * w, 60));
        g.setClip(clip);
    }

    /** A shield that is up. */
    private static void shield(Graphics2D g) {
        Path2D plate = new Path2D.Double();
        plate.moveTo(50, 5);
        plate.curveTo(62, 14, 76, 18, 88, 18);
        plate.curveTo(90, 56, 76, 82, 50, 96);
        plate.curveTo(24, 82, 10, 56, 12, 18);
        plate.curveTo(24, 18, 38, 14, 50, 5);
        plate.closePath();
        halo(g, plate);
        inked(g, plate, new GradientPaint(20, 10, new Color(0xD8FFB0), 80, 90, new Color(0x0E8A28)), 3.6f);
        AffineTransform in = AffineTransform.getTranslateInstance(50, 49);
        in.scale(0.70, 0.70);
        in.translate(-50, -49);
        inked(g, in.createTransformedShape(plate), new GradientPaint(30, 20, new Color(0x4CE04A), 70, 80, new Color(0x0B6B1D)), 2.4f);
        inked(g, poly(56, 24, 36, 53, 48, 53, 43, 76, 65, 46, 52, 46), new GradientPaint(40, 24, Color.WHITE, 60, 76, new Color(0xE6FFB0)), 2.4f);
    }

    /** A side of a module with nothing sticking out of it: what hits it bounces off. */
    private static void smooth(Graphics2D g) {
        Shape block = new RoundRectangle2D.Double(10, 54, 80, 40, 10, 10);
        Path2D bounce = new Path2D.Double();
        bounce.moveTo(20, 8);
        bounce.lineTo(44, 40);
        bounce.lineTo(66, 18);
        Shape head = poly(58, 10, 84, 4, 77, 31);
        g.setStroke(new BasicStroke(21, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(RIM);
        g.draw(bounce);
        halo(g, block, head);
        g.setColor(INK);
        g.setStroke(new BasicStroke(16, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(bounce);
        g.setColor(new Color(0xFF9A2E));
        g.setStroke(new BasicStroke(8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(bounce);
        inked(g, head, new Color(0xFF9A2E), 3f);
        inked(g, block, new GradientPaint(10, 54, new Color(0xF4F7FF), 80, 94, new Color(0x6C789C)), 3.4f);
        inked(g, new RoundRectangle2D.Double(10, 54, 80, 12, 8, 8), new Color(0xFFFFFF), 2.6f);
        g.setColor(new Color(0x4A5478));
        for (int x = 20; x <= 80; x += 20) g.fill(new Ellipse2D.Double(x - 3, 77, 6, 6));
    }

    /** The end of the flight. */
    private static void flag(Graphics2D g) {
        Shape pole = new RoundRectangle2D.Double(16, 6, 8, 88, 6, 6);
        Path2D cloth = new Path2D.Double();
        cloth.moveTo(24, 12);
        cloth.curveTo(42, 2, 60, 24, 90, 12);
        cloth.lineTo(90, 56);
        cloth.curveTo(60, 68, 42, 46, 24, 56);
        cloth.closePath();
        halo(g, pole, cloth);
        inked(g, cloth, Color.WHITE, 3.4f);
        Shape clip = g.getClip();
        g.clip(cloth);
        g.setColor(INK);
        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 5; col++) {
                if ((row + col) % 2 == 0) g.fill(new Rectangle2D.Double(24 + col * 13.2, 1 + row * 13.4 + Math.sin(col * 1.4) * -3, 13.2, 13.4));
            }
        }
        g.setClip(clip);
        g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(cloth);
        inked(g, pole, new GradientPaint(16, 0, new Color(0xFFE08A), 24, 0, new Color(0xB5700E)), 3f);
    }

    /** The ship everybody would rather have built. */
    private static void star(Graphics2D g) {
        Path2D star = new Path2D.Double();
        for (int i = 0; i < 10; i++) {
            double r = i % 2 == 0 ? 46 : 21, a = -Math.PI / 2 + i * Math.PI / 5;
            if (i == 0) star.moveTo(50 + r * Math.cos(a), 53 + r * Math.sin(a));
            else star.lineTo(50 + r * Math.cos(a), 53 + r * Math.sin(a));
        }
        star.closePath();
        halo(g, star);
        inked(g, star, new GradientPaint(30, 8, new Color(0xFFF6B4), 70, 92, new Color(0xF08A0A)), 3.6f);
        g.setColor(new Color(255, 255, 255, 170));
        g.fill(poly(50, 17, 57, 39, 50, 53, 43, 39));
    }

    /** A module that is not there any more. */
    private static void wreck(Graphics2D g) {
        Path2D burst = new Path2D.Double();
        double[] reach = {46, 24, 40, 20, 47, 25, 38, 22, 46, 20, 42, 24, 47, 21, 39, 23};
        for (int i = 0; i < reach.length; i++) {
            double a = -1.35 + i * 2 * Math.PI / reach.length;
            if (i == 0) burst.moveTo(50 + reach[i] * Math.cos(a), 50 + reach[i] * Math.sin(a));
            else burst.lineTo(50 + reach[i] * Math.cos(a), 50 + reach[i] * Math.sin(a));
        }
        burst.closePath();
        halo(g, burst);
        inked(g, burst, new RadialGradientPaint(new Point2D.Double(50, 50), 46, new float[]{0, 0.4f, 1},
                new Color[]{new Color(0xFFF9C8), new Color(0xFFB52A), new Color(0xE8360C)}), 3.4f);
        inked(g, poly(38, 40, 56, 34, 66, 48, 58, 64, 42, 62, 34, 52), new GradientPaint(36, 36, new Color(0xE8ECF8), 64, 64, new Color(0x59648A)), 3f);
        g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D crack = new Path2D.Double();
        crack.moveTo(47, 37);
        crack.lineTo(52, 47);
        crack.lineTo(46, 52);
        crack.lineTo(52, 63);
        g.draw(crack);
    }

    /** Nothing will stop it. */
    private static void never(Graphics2D g) {
        Path2D cross = poly(22, 8, 50, 36, 78, 8, 92, 22, 64, 50, 92, 78, 78, 92, 50, 64, 22, 92, 8, 78, 36, 50, 8, 22);
        halo(g, cross);
        inked(g, cross, new GradientPaint(20, 8, new Color(0xFF9A86), 80, 92, new Color(0xC2160C)), 3.6f);
    }

    /** The ink runs thicker around the whole figure than inside it, and the pale rim is outside the ink. */
    private static void halo(Graphics2D g, Shape... parts) {
        for (int rim = 0; rim < 2; rim++) {
            g.setColor(rim == 0 ? RIM : INK);
            g.setStroke(new BasicStroke(rim == 0 ? 13 : 8, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (Shape part : parts) g.draw(part);
        }
    }
}
