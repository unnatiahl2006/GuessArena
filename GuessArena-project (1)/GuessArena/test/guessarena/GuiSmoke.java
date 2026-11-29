package guessarena;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;

public class GuiSmoke {
    @SuppressWarnings("unchecked")
    static <T> T get(Object o, String f) throws Exception { Field x = o.getClass().getDeclaredField(f); x.setAccessible(true); return (T) x.get(o); }
    static void shot(Window w, String file) throws Exception {
        BufferedImage im = new BufferedImage(w.getWidth(), w.getHeight(), BufferedImage.TYPE_INT_RGB);
        SwingUtilities.invokeAndWait(() -> w.paint(im.getGraphics()));
        ImageIO.write(im, "png", new File("/tmp/shots/" + file));
    }
    static void ui(Runnable r) throws Exception { SwingUtilities.invokeAndWait(r); }

    public static void main(String[] a) throws Exception {
        new File("/tmp/shots").mkdirs();
        Main[] m = new Main[1]; HostWindow[] h = new HostWindow[1]; ArenaFrame[] p = new ArenaFrame[2];
        ui(() -> { m[0] = new Main(); m[0].setVisible(true); h[0] = new HostWindow(); h[0].setVisible(true);
                   p[0] = new ArenaFrame("localhost", 5050); p[1] = new ArenaFrame("localhost", 5050);
                   p[0].setVisible(true); p[1].setVisible(true); });
        Thread.sleep(500);
        shot(m[0], "1_menu.png"); shot(p[0], "2_connect.png");
        ui(() -> ((JButton) get2(h[0], "startServerBtn")).doClick());
        Thread.sleep(300);
        String[] names = {"Unnati", "Rahul"};
        for (int i = 0; i < 2; i++) { final int k = i;
            ui(() -> { try { ((JTextField) get(p[k], "nameField")).setText(names[k]); ((JButton) get(p[k], "connectBtn")).doClick(); } catch (Exception e) { throw new RuntimeException(e); } });
            Thread.sleep(400); }
        shot(p[0], "3_lobby.png"); shot(h[0], "4_host.png");
        ui(() -> ((JButton) get2(h[0], "startGameBtn")).doClick());
        Thread.sleep(1500);
        ui(() -> { try { ((JTextField) get(p[0], "guessField")).setText("50"); ((JButton) get(p[0], "guessBtn")).doClick(); } catch (Exception e) { throw new RuntimeException(e); } });
        Thread.sleep(500);
        shot(p[0], "5_game.png");
        System.out.println("shots done");
        System.exit(0);
    }
    static Object get2(Object o, String f) { try { return get(o, f); } catch (Exception e) { throw new RuntimeException(e); } }
}
