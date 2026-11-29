package guessarena;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;

/** Shared colours, fonts and small styled widgets so every window looks consistent. */
public final class Theme {
    public static final Color BG     = new Color(0x12, 0x14, 0x2B);
    public static final Color PANEL  = new Color(0x1C, 0x1F, 0x3D);
    public static final Color FIELD  = new Color(0x26, 0x2A, 0x50);
    public static final Color ACCENT = new Color(0xFF, 0xB8, 0x3D);
    public static final Color BLUE   = new Color(0x5B, 0x8C, 0xFF);
    public static final Color TEXT   = new Color(0xEE, 0xF0, 0xFF);
    public static final Color MUTED  = new Color(0x9A, 0xA0, 0xC8);
    public static final Color GOOD   = new Color(0x4C, 0xD9, 0x8A);
    public static final Color BAD    = new Color(0xFF, 0x6B, 0x6B);

    private Theme() { }

    public static Font font(int style, int size) { return new Font("SansSerif", style, size); }

    public static JLabel label(String text, int style, int size, Color c) {
        JLabel l = new JLabel(text);
        l.setFont(font(style, size));
        l.setForeground(c);
        return l;
    }

    public static JPanel panel(LayoutManager lm) {
        JPanel p = new JPanel(lm);
        p.setBackground(PANEL);
        return p;
    }

    public static void field(JTextField f) {
        f.setBackground(FIELD);
        f.setForeground(TEXT);
        f.setCaretColor(ACCENT);
        f.setFont(font(Font.PLAIN, 15));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x3A, 0x3F, 0x70)), new EmptyBorder(7, 10, 7, 10)));
    }

    public static void textArea(JTextArea a) {
        a.setBackground(FIELD);
        a.setForeground(TEXT);
        a.setCaretColor(ACCENT);
        a.setFont(font(Font.PLAIN, 13));
        a.setEditable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(new EmptyBorder(6, 8, 6, 8));
    }

    public static JScrollPane scroll(Component c) {
        JScrollPane s = new JScrollPane(c);
        s.setBorder(BorderFactory.createLineBorder(new Color(0x3A, 0x3F, 0x70)));
        s.getViewport().setBackground(FIELD);
        return s;
    }

    public static void table(JTable t) {
        t.setBackground(FIELD);
        t.setForeground(TEXT);
        t.setRowHeight(30);
        t.setFont(font(Font.PLAIN, 14));
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setSelectionBackground(new Color(0x3A, 0x3F, 0x70));
        t.setFillsViewportHeight(true);
        t.setEnabled(false);
        JTableHeader h = t.getTableHeader();
        h.setBackground(PANEL);
        h.setForeground(ACCENT);
        h.setFont(font(Font.BOLD, 13));
        h.setReorderingAllowed(false);
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        center.setBackground(FIELD);
        center.setForeground(TEXT);
        for (int i = 0; i < t.getColumnCount(); i++) t.getColumnModel().getColumn(i).setCellRenderer(center);
    }

    /** Rounded flat button that looks the same on every OS. */
    public static final class FlatButton extends JButton {
        private final Color base;

        public FlatButton(String text, Color base, Color fg) {
            super(text);
            this.base = base;
            setForeground(fg);
            setFont(font(Font.BOLD, 14));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(10, 22, 10, 22));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = !isEnabled() ? new Color(0x3A, 0x3F, 0x70)
                    : getModel().isPressed() ? base.darker()
                    : getModel().isRollover() ? base.brighter() : base;
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static FlatButton primary(String t) { return new FlatButton(t, ACCENT, new Color(0x2A, 0x1A, 0x00)); }
    public static FlatButton secondary(String t) { return new FlatButton(t, BLUE, Color.WHITE); }
    public static FlatButton danger(String t) { return new FlatButton(t, new Color(0xD9, 0x4F, 0x4F), Color.WHITE); }
}
