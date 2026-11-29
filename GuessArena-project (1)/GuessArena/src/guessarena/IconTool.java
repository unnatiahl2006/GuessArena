package guessarena;

import javax.imageio.ImageIO;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;

/** Build-time helper: writes guessarena.png and a multi-size guessarena.ico (used by jpackage for the .exe). */
public final class IconTool {
    public static void main(String[] args) throws IOException {
        System.setProperty("java.awt.headless", "true");
        Path dir = Paths.get(args.length > 0 ? args[0] : "assets");
        Files.createDirectories(dir);
        ImageIO.write(Logo.render(512), "png", dir.resolve("guessarena.png").toFile());

        int[] sizes = {16, 24, 32, 48, 64, 128, 256};
        List<byte[]> pngs = new ArrayList<>();
        for (int sz : sizes) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ImageIO.write(Logo.render(sz), "png", bos);
            pngs.add(bos.toByteArray());
        }
        int header = 6 + 16 * sizes.length, total = header;
        for (byte[] b : pngs) total += b.length;
        ByteBuffer bb = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        bb.putShort((short) 0).putShort((short) 1).putShort((short) sizes.length);
        int offset = header;
        for (int i = 0; i < sizes.length; i++) {
            bb.put((byte) (sizes[i] >= 256 ? 0 : sizes[i])).put((byte) (sizes[i] >= 256 ? 0 : sizes[i]));
            bb.put((byte) 0).put((byte) 0).putShort((short) 1).putShort((short) 32);
            bb.putInt(pngs.get(i).length).putInt(offset);
            offset += pngs.get(i).length;
        }
        for (byte[] b : pngs) bb.put(b);
        Files.write(dir.resolve("guessarena.ico"), bb.array());
        System.out.println("Icons written to " + dir.toAbsolutePath());
    }
}
