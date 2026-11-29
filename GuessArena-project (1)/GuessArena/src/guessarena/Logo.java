package guessarena;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/** The GuessArena logo, drawn in code so it scales crisply to any icon size. */
public final class Logo {
    private Logo() { }

    public static BufferedImage render(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        float s = size;

        // rounded badge with a blue -> violet gradient
        g.setPaint(new GradientPaint(0, 0, new Color(0x4F, 0x86, 0xFF), s, s, new Color(0x8A, 0x4D, 0xFF)));
        g.fill(new RoundRectangle2D.Float(s * 0.04f, s * 0.04f, s * 0.92f, s * 0.92f, s * 0.30f, s * 0.30f));

        // faint "target" rings = the arena
        g.setStroke(new BasicStroke(s * 0.035f));
        g.setColor(new Color(255, 255, 255, 55));
        for (float r : new float[]{0.40f, 0.29f}) {
            g.draw(new Ellipse2D.Float(s * (0.5f - r), s * (0.5f - r), s * 2 * r, s * 2 * r));
        }

        // big question mark
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, Math.max(8, (int) (s * 0.64))));
        FontMetrics fm = g.getFontMetrics();
        String q = "?";
        g.drawString(q, (s - fm.stringWidth(q)) / 2f, s * 0.5f + (fm.getAscent() - fm.getDescent()) / 2f);

        // golden star = the winner
        g.setColor(new Color(0xFF, 0xC8, 0x3D));
        g.fill(star(s * 0.77f, s * 0.24f, s * 0.15f, s * 0.065f));
        g.dispose();
        return img;
    }

    private static Path2D star(float cx, float cy, float outer, float inner) {
        Path2D p = new Path2D.Float();
        for (int i = 0; i < 10; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float r = (i % 2 == 0) ? outer : inner;
            float x = cx + (float) Math.cos(a) * r, y = cy + (float) Math.sin(a) * r;
            if (i == 0) p.moveTo(x, y); else p.lineTo(x, y);
        }
        p.closePath();
        return p;
    }

    /** Several sizes so Windows/Swing can pick the sharpest one (title bar, taskbar, Alt-Tab). */
    public static List<Image> icons() {
        List<Image> l = new ArrayList<>();
        for (int sz : new int[]{16, 24, 32, 48, 64, 128, 256}) l.add(render(sz));
        return l;
    }
}
