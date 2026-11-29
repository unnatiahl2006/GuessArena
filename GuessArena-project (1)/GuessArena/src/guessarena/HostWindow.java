package guessarena;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.net.*;
import java.util.*;
import java.util.List;

/** Host window: start the server, watch the lobby, configure and start games, see the hall of fame. */
public class HostWindow extends JFrame implements GameServer.Listener {
    private GameServer server;
    private final JSpinner portSpin = new JSpinner(new SpinnerNumberModel(5050, 1024, 65535, 1));
    private final JComboBox<String> modeBox = new JComboBox<>(new String[]{"Guess the Number (1-100)", "Unscramble the Word"});
    private final JSpinner roundsSpin = new JSpinner(new SpinnerNumberModel(5, 1, 20, 1));
    private final JSpinner secsSpin = new JSpinner(new SpinnerNumberModel(30, 5, 120, 5));
    private final Theme.FlatButton startServerBtn = Theme.primary("Start Server");
    private final Theme.FlatButton stopServerBtn = Theme.danger("Stop Server");
    private final Theme.FlatButton startGameBtn = Theme.primary("Start Game");
    private final Theme.FlatButton joinBtn = Theme.secondary("Join as Player");
    private final JLabel addrLbl = Theme.label("Server is not running", Font.BOLD, 14, Theme.MUTED);
    private final JLabel phaseLbl = Theme.label(" ", Font.PLAIN, 14, Theme.ACCENT);
    private final DefaultListModel<String> playersModel = new DefaultListModel<>();
    private final JTextArea logArea = new JTextArea();
    private final DefaultTableModel hallModel = new DefaultTableModel(new Object[]{"#", "Player", "Wins", "Games", "Total score"}, 0);

    public HostWindow() {
        super("GuessArena - Host");
        setIconImages(Logo.icons());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { if (server != null) server.stop(); }
        });
        JPanel p = new JPanel(new BorderLayout(14, 14));
        p.setBackground(Theme.BG);
        p.setBorder(new EmptyBorder(18, 22, 18, 22));
        p.add(buildSettings(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(Theme.PANEL);
        tabs.setForeground(Theme.TEXT);
        tabs.addTab("Live lobby", buildLive());
        tabs.addTab("Hall of fame", buildHall());
        p.add(tabs, BorderLayout.CENTER);
        setContentPane(p);
        setSize(900, 640);
        setMinimumSize(new Dimension(820, 560));
        setLocationByPlatform(true);
        updateButtons(false);
    }

    private JPanel buildSettings() {
        JPanel s = Theme.panel(new GridBagLayout());
        s.setBorder(new EmptyBorder(14, 16, 14, 16));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 6, 5, 6); c.anchor = GridBagConstraints.WEST;
        for (JComponent j : new JComponent[]{portSpin, modeBox, roundsSpin, secsSpin}) { j.setFont(Theme.font(Font.PLAIN, 14)); }
        Object[][] items = {{"Port", portSpin}, {"Game", modeBox}, {"Rounds", roundsSpin}, {"Seconds / round", secsSpin}};
        c.gridy = 0;
        for (Object[] it : items) {
            c.gridx = GridBagConstraints.RELATIVE;
            s.add(Theme.label((String) it[0], Font.PLAIN, 13, Theme.MUTED), c);
            s.add((JComponent) it[1], c);
        }
        c.gridy = 1; c.gridx = 0; c.gridwidth = 8; c.fill = GridBagConstraints.NONE;
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        btns.setOpaque(false);
        btns.add(startServerBtn); btns.add(stopServerBtn); btns.add(startGameBtn); btns.add(joinBtn);
        s.add(btns, c);
        c.gridy = 2;
        s.add(addrLbl, c);
        c.gridy = 3;
        s.add(phaseLbl, c);

        startServerBtn.addActionListener(e -> startServer());
        stopServerBtn.addActionListener(e -> stopServer());
        startGameBtn.addActionListener(e -> startGame());
        joinBtn.addActionListener(e -> new ArenaFrame("localhost", (Integer) portSpin.getValue()).setVisible(true));
        return s;
    }

    private JPanel buildLive() {
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setBackground(Theme.BG);
        p.setBorder(new EmptyBorder(12, 0, 0, 0));
        JPanel left = Theme.panel(new BorderLayout(0, 8));
        left.setBorder(new EmptyBorder(12, 12, 12, 12));
        left.add(Theme.label("Connected players", Font.BOLD, 15, Theme.ACCENT), BorderLayout.NORTH);
        JList<String> list = new JList<>(playersModel);
        list.setBackground(Theme.FIELD); list.setForeground(Theme.TEXT); list.setFont(Theme.font(Font.PLAIN, 15));
        left.add(Theme.scroll(list), BorderLayout.CENTER);
        left.setPreferredSize(new Dimension(240, 100));
        JPanel right = Theme.panel(new BorderLayout(0, 8));
        right.setBorder(new EmptyBorder(12, 12, 12, 12));
        right.add(Theme.label("Server log", Font.BOLD, 15, Theme.ACCENT), BorderLayout.NORTH);
        Theme.textArea(logArea);
        right.add(Theme.scroll(logArea), BorderLayout.CENTER);
        p.add(left, BorderLayout.WEST);
        p.add(right, BorderLayout.CENTER);
        return p;
    }

    private JPanel buildHall() {
        JPanel p = Theme.panel(new BorderLayout(0, 8));
        p.setBorder(new EmptyBorder(12, 12, 12, 12));
        JTable t = new JTable(hallModel);
        Theme.table(t);
        t.getColumnModel().getColumn(0).setMaxWidth(50);
        p.add(Theme.scroll(t), BorderLayout.CENTER);
        p.add(Theme.label("All-time results are saved on this computer (~/.guessarena/leaderboard.csv).", Font.ITALIC, 12, Theme.MUTED), BorderLayout.SOUTH);
        return p;
    }

    // ------------------------------------------------------------------ actions

    private void startServer() {
        int port = (Integer) portSpin.getValue();
        GameServer s = new GameServer(port, this);
        try {
            s.start();
        } catch (BindException e) {
            JOptionPane.showMessageDialog(this, "Port " + port + " is already in use.\nClose the other program or choose a different port.", "Cannot start server", JOptionPane.ERROR_MESSAGE);
            return;
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Could not start the server:\n" + e.getMessage(), "Cannot start server", JOptionPane.ERROR_MESSAGE);
            return;
        }
        server = s;
        StringBuilder sb = new StringBuilder("Other computers connect to:  ");
        List<String> ips = localAddresses();
        sb.append(ips.isEmpty() ? "(no network found - use localhost)" : String.join(" , ", ips)).append("   port ").append(port);
        addrLbl.setText(sb.toString());
        addrLbl.setForeground(Theme.GOOD);
        updateButtons(true);
        refreshHall();
    }

    private void stopServer() {
        if (server != null) server.stop();
        server = null;
        playersModel.clear();
        addrLbl.setText("Server is not running");
        addrLbl.setForeground(Theme.MUTED);
        phaseLbl.setText(" ");
        updateButtons(false);
    }

    private void startGame() {
        if (server == null) return;
        try {
            GameServer.Mode m = modeBox.getSelectedIndex() == 0 ? GameServer.Mode.NUMBER : GameServer.Mode.WORD;
            server.startGame(m, (Integer) roundsSpin.getValue(), (Integer) secsSpin.getValue());
        } catch (IllegalStateException | IllegalArgumentException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Cannot start game", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void updateButtons(boolean running) {
        startServerBtn.setEnabled(!running);
        portSpin.setEnabled(!running);
        stopServerBtn.setEnabled(running);
        startGameBtn.setEnabled(running);
        joinBtn.setEnabled(running);
    }

    private void refreshHall() {
        hallModel.setRowCount(0);
        GameServer s = server;
        if (s == null) return;
        int i = 1;
        for (Leaderboard.Entry e : s.leaderboard().top()) hallModel.addRow(new Object[]{i++, e.name, e.wins, e.games, e.totalScore});
    }

    static List<String> localAddresses() {
        List<String> out = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) if (a instanceof Inet4Address) out.add(a.getHostAddress());
            }
        } catch (SocketException ignored) { }
        return out;
    }

    // ------------------------------------------------------------------ server callbacks (any thread)

    @Override public void log(String line) {
        SwingUtilities.invokeLater(() -> { logArea.append(line + "\n"); logArea.setCaretPosition(logArea.getDocument().getLength()); });
    }

    @Override public void playersChanged(List<String> names) {
        SwingUtilities.invokeLater(() -> { playersModel.clear(); for (String n : names) playersModel.addElement("  " + n); });
    }

    @Override public void phaseChanged(String d) {
        SwingUtilities.invokeLater(() -> { phaseLbl.setText("Status: " + d); refreshHall(); });
    }
}
