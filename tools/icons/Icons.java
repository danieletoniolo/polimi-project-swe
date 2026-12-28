import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Makes the packaged app's icons from the game's own, in the three forms jpackage wants.
 *
 * Without them the installed game showed Java's mascot in the Dock, the Finder and the taskbar,
 * while the face the game already had was only ever seen in the window's title bar. Written
 * in Java rather than with the Mac's iconutil so that it runs wherever the game is built: both
 * containers are a header and a list of PNGs.
 *
 *   java tools/icons/Icons.java src/main/resources/image/background/galaxyTruckerIcon.png packaging
 *
 * The source is 512 pixels square, drawn by tools/art/cards/tiles.py, so nothing bigger is made: a
 * 1024 drawn from it would only be the same picture, blurred.
 */
public class Icons {
    public static void main(String[] args) throws IOException {
        BufferedImage source = ImageIO.read(new File(args[0]));
        Path out = Path.of(args[1]);
        Files.createDirectories(out);

        ImageIO.write(scaled(source, 512), "png", out.resolve("icon.png").toFile());

        // macOS: the PNG-carrying types, at 1x and 2x for each point size up to 256, and 512 at 1x.
        Map<String, Integer> icns = new LinkedHashMap<>();
        icns.put("icp4", 16);
        icns.put("ic11", 32);
        icns.put("icp5", 32);
        icns.put("ic12", 64);
        icns.put("ic07", 128);
        icns.put("ic13", 256);
        icns.put("ic08", 256);
        icns.put("ic14", 512);
        icns.put("ic09", 512);
        ByteArrayOutputStream entries = new ByteArrayOutputStream();
        DataOutputStream data = new DataOutputStream(entries);
        for (Map.Entry<String, Integer> entry : icns.entrySet()) {
            byte[] png = png(scaled(source, entry.getValue()));
            data.writeBytes(entry.getKey());
            data.writeInt(png.length + 8);
            data.write(png);
        }
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        DataOutputStream header = new DataOutputStream(file);
        header.writeBytes("icns");
        header.writeInt(entries.size() + 8);
        header.write(entries.toByteArray());
        Files.write(out.resolve("icon.icns"), file.toByteArray());

        // Windows: an ICO whose images are PNGs, which every Windows since Vista reads.
        List<Integer> sizes = List.of(16, 24, 32, 48, 64, 128, 256);
        byte[][] pngs = new byte[sizes.size()][];
        for (int i = 0; i < sizes.size(); i++) {
            pngs[i] = png(scaled(source, sizes.get(i)));
        }
        int offset = 6 + 16 * sizes.size();
        ByteBuffer ico = ByteBuffer.allocate(offset + java.util.Arrays.stream(pngs).mapToInt(b -> b.length).sum())
                .order(ByteOrder.LITTLE_ENDIAN);
        ico.putShort((short) 0).putShort((short) 1).putShort((short) sizes.size());
        for (int i = 0; i < sizes.size(); i++) {
            int size = sizes.get(i);
            ico.put((byte) (size == 256 ? 0 : size)).put((byte) (size == 256 ? 0 : size))
                    .put((byte) 0).put((byte) 0)
                    .putShort((short) 1).putShort((short) 32)
                    .putInt(pngs[i].length).putInt(offset);
            offset += pngs[i].length;
        }
        for (byte[] png : pngs) {
            ico.put(png);
        }
        Files.write(out.resolve("icon.ico"), ico.array());

        System.out.println("icon.png, icon.icns, icon.ico in " + out);
    }

    /**
     * Square, at that size. Going down, halved a step at a time: one big jump with any filter
     * throws away most of the pixels it should have averaged, and the result glitters.
     */
    static BufferedImage scaled(BufferedImage source, int size) {
        BufferedImage current = source;
        int width = source.getWidth();
        while (width / 2 >= size) {
            width /= 2;
            current = draw(current, width);
        }
        return width == size ? current : draw(current, size);
    }

    private static BufferedImage draw(BufferedImage from, int size) {
        BufferedImage to = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = to.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(from, 0, 0, size, size, null);
        g.dispose();
        return to;
    }

    private static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(image, "png", bytes);
        return bytes.toByteArray();
    }
}
