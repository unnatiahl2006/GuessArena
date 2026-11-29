package guessarena;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.net.*;

/** Player window: connect -> lobby -> live round -> winner announcement. */
public class ArenaFrame extends JFrame implements GameClient.Listener {
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private GameClient client;
    private boolean joined;
    private String myName = "", mode = "NUMBER";

    // connect card
    private final JTextField hostField = new JTextField("localhost"), portField = new JTextField("5050"), nameField = new JTextField();
    private final JLabel status = Theme.label(" ", Font.PLAIN, 13, Theme.MUTED);
    private final Theme.FlatButton connectBtn = Theme.primary("Join Game");
    // lobby card
    private final DefaultListModel<String> lobbyModel = new DefaultListModel<>();
    private final JTextArea chatArea = new JTextArea();
    private final JTextField chatField = new JTextField();
    // game card
    private final JLabel roundLbl = Theme.label("Round", Font.BOLD, 16, Theme.TEXT);
    private final JLabel timerLbl = Theme.label("0", Font.BOLD, 44, Theme.ACCENT);
    private final JLabel promptLbl = Theme.label(" ", Font.BOLD, 30, Theme.TEXT);
    private final JLabel hintLbl = Theme.label(" ", Font.PLAIN, 16, Theme.MUTED);
    private final JLabel resultLbl = Theme.label(" ", Font.BOLD, 16, Theme.GOOD);
    private final JTextField guessField = new JTextField();
    private final Theme.FlatButton guessBtn = Theme.primary("Guess");
    private final DefaultTableModel rankModel = new DefaultTableModel(new Object[]{"#", "Player", "Score"}, 0);
    // game-over card
    private final JLabel winnerLbl = Theme.label(" ", Font.BOLD, 30, Theme.ACCENT);
    private final DefaultTableModel overModel = new DefaultTableModel(new Object[]{"#", "Player", "Score"}, 0);

    public ArenaFrame(String host, int port) {
        super("GuessArena - Player");
        hostField.setText(host);
        portField.setText(String.valueOf(port));
        setIconImages(Logo.icons());
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { if (client != null) client.close(); }
        });
        root.setBackground(Theme.BG);
        root.add(buildConnect(), "connect");
        root.add(buildLobby(), "lobby");
        root.add(buildGame(), "game");
        root.add(buildOver(), "over");
        setContentPane(root);
        setSize(920, 620);
        setMinimumSize(new Dimension(820, 560));
        setLocationByPlatform(true);
    }

    // ------------------------------------------------------------------ cards

    private JPanel buildConnect() {
        JPanel bg = new JPanel(new GridBagLayout());
        bg.setBackground(Theme.BG);
        JPanel box = Theme.panel(new GridBagLayout());
        box.setBorder(new EmptyBorder(28, 36, 28, 36));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridwidth = 2; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(4, 0, 4, 0);
        JLabel logo = new JLabel(new ImageIcon(Logo.render(84)));
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        box.add(logo, c);
        JLabel t = Theme.label("Join a Game", Font.BOLD, 26, Theme.TEXT);
        t.setHorizontalAlignment(SwingConstants.CENTER);
        box.add(t, c);
        for (JTextField f : new JTextField[]{hostField, portField, nameField}) Theme.field(f);
        c.gridwidth = 1;
        String[] labels = {"Server address", "Port", "Your name"};
        JTextField[] fields = {hostField, portField, nameField};
        for (int i = 0; i < 3; i++) {
            c.gridx = 0; c.weightx = 0; c.insets = new Insets(8, 0, 8, 14);
            box.add(Theme.label(labels[i], Font.PLAIN, 14, Theme.MUTED), c);
            c.gridx = 1; c.weightx = 1; c.insets = new Insets(8, 0, 8, 0);
            fields[i].setColumns(16);
            box.add(fields[i], c);
        }
        c.gridx = 0; c.gridwidth = 2; c.insets = new Insets(14, 0, 4, 0);
        box.add(connectBtn, c);
        status.setHorizontalAlignment(SwingConstants.CENTER);
        c.insets = new Insets(6, 0, 0, 0);
        box.add(status, c);
        bg.add(box);
        connectBtn.addActionListener(e -> doConnect());
        nameField.addActionListener(e -> doConnect());
        return bg;
    }

    private JPanel buildLobby() {
        JPanel p = new JPanel(new BorderLayout(16, 16));
        p.setBackground(Theme.BG);
        p.setBorder(new EmptyBorder(20, 24, 20, 24));
        p.add(Theme.label("Game Lobby", Font.BOLD, 26, Theme.TEXT), BorderLayout.NORTH);

        JPanel left = Theme.panel(new BorderLayout(0, 8));
        left.setBorder(new EmptyBorder(14, 14, 14, 14));
        left.add(Theme.label("Players in lobby", Font.BOLD, 15, Theme.ACCENT), BorderLayout.NORTH);
        JList<String> list = new JList<>(lobbyModel);
        list.setBackground(Theme.FIELD); list.setForeground(Theme.TEXT); list.setFont(Theme.font(Font.PLAIN, 16));
        list.setFixedCellHeight(32);
        left.add(Theme.scroll(list), BorderLayout.CENTER);
        left.setPreferredSize(new Dimension(280, 100));

        JPanel right = Theme.panel(new BorderLayout(0, 8));
        right.setBorder(new EmptyBorder(14, 14, 14, 14));
        right.add(Theme.label("Lobby chat", Font.BOLD, 15, Theme.ACCENT), BorderLayout.NORTH);
        Theme.textArea(chatArea);
        right.add(Theme.scroll(chatArea), BorderLayout.CENTER);
        Theme.field(chatField);
        Theme.FlatButton send = Theme.secondary("Send");
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.add(chatField, BorderLayout.CENTER);
        row.add(send, BorderLayout.EAST);
        right.add(row, BorderLayout.SOUTH);
        Runnable sendChat = () -> {
            String s = chatField.getText().trim();
            if (!s.isEmpty() && client != null) client.chat(s);
            chatField.setText("");
        };
        send.addActionListener(e -> sendChat.run());
        chatField.addActionListener(e -> sendChat.run());

        JPanel mid = new JPanel(new BorderLayout(16, 0));
        mid.setOpaque(false);
        mid.add(left, BorderLayout.WEST);
        mid.add(right, BorderLayout.CENTER);
        p.add(mid, BorderLayout.CENTER);
        p.add(Theme.label("Waiting for the host to start the game...", Font.ITALIC, 14, Theme.MUTED), BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildGame() {
        JPanel p = new JPanel(new BorderLayout(16, 16));
        p.setBackground(Theme.BG);
        p.setBorder(new EmptyBorder(20, 24, 20, 24));

        JPanel top = Theme.panel(new BorderLayout());
        top.setBorder(new EmptyBorder(10, 18, 10, 18));
        top.add(roundLbl, BorderLayout.WEST);
        top.add(timerLbl, BorderLayout.EAST);
        p.add(top, BorderLayout.NORTH);

        JPanel center = Theme.panel(new GridBagLayout());
        center.setBorder(new EmptyBorder(20, 20, 20, 20));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.fill = GridBagConstraints.HORIZONTAL; c.weightx = 1; c.insets = new Insets(8, 0, 8, 0);
        for (JLabel l : new JLabel[]{promptLbl, hintLbl, resultLbl}) l.setHorizontalAlignment(SwingConstants.CENTER);
        center.add(promptLbl, c);
        center.add(hintLbl, c);
        Theme.field(guessField);
        guessField.setFont(Theme.font(Font.BOLD, 22));
        guessField.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.add(guessField, BorderLayout.CENTER);
        row.add(guessBtn, BorderLayout.EAST);
        center.add(row, c);
        center.add(resultLbl, c);
        p.add(center, BorderLayout.CENTER);

        JPanel side = Theme.panel(new BorderLayout(0, 8));
        side.setBorder(new EmptyBorder(14, 14, 14, 14));
        side.add(Theme.label("Live ranking", Font.BOLD, 15, Theme.ACCENT), BorderLayout.NORTH);
        JTable table = new JTable(rankModel);
        Theme.table(table);
        table.getColumnModel().getColumn(0).setMaxWidth(40);
        side.add(Theme.scroll(table), BorderLayout.CENTER);
        side.setPreferredSize(new Dimension(280, 100));
        p.add(side, BorderLayout.EAST);

        guessBtn.addActionListener(e -> submitGuess());
        guessField.addActionListener(e -> submitGuess());
        return p;
    }

    private JPanel buildOver() {
        JPanel p = new JPanel(new BorderLayout(16, 16));
        p.setBackground(Theme.BG);
        p.setBorder(new EmptyBorder(24, 40, 24, 40));
        JPanel head = new JPanel(new GridLayout(2, 1));
        head.setOpaque(false);
        JLabel small = Theme.label("GAME OVER", Font.BOLD, 14, Theme.MUTED);
        small.setHorizontalAlignment(SwingConstants.CENTER);
        winnerLbl.setHorizontalAlignment(SwingConstants.CENTER);
        head.add(small);
        head.add(winnerLbl);
        p.add(head, BorderLayout.NORTH);
        JTable table = new JTable(overModel);
        Theme.table(table);
        table.getColumnModel().getColumn(0).setMaxWidth(50);
        p.add(Theme.scroll(table), BorderLayout.CENTER);
        Theme.FlatButton back = Theme.primary("Back to Lobby");
        back.addActionListener(e -> cards.show(root, "lobby"));
        JPanel bp = new JPanel();
        bp.setOpaque(false);
        bp.add(back);
        p.add(bp, BorderLayout.SOUTH);
        return p;
    }

    // ------------------------------------------------------------------ actions

    private void doConnect() {
        String host = hostField.getText().trim();
        String name = nameField.getText().trim();
        int port;
        try {
            port = Integer.parseInt(portField.getText().trim());
            if (port < 1 || port > 65535) throw new NumberFormatException();
        } catch (NumberFormatException e) { setStatus("Port must be a number from 1 to 65535.", Theme.BAD); return; }
        if (host.isEmpty()) { setStatus("Please enter the server address.", Theme.BAD); return; }
        if (!name.matches("[A-Za-z0-9_]{2,12}")) { setStatus("Name: 2-12 letters, digits or _ (no spaces).", Theme.BAD); return; }

        connectBtn.setEnabled(false);
        setStatus("Connecting...", Theme.MUTED);
        joined = false;
        client = new GameClient();
        final GameClient cl = client;
        new Thread(() -> {
            try {
                cl.connect(host, port, name, this);
            } catch (UnknownHostException e) { fail("Unknown host '" + host + "'. Check the address.");
            } catch (SocketTimeoutException e) { fail("Timed out. Check the IP address and that the firewall allows the port.");
            } catch (ConnectException e) { fail("Nobody is listening at " + host + ":" + port + ". Is the host's server started?");
            } catch (IOException e) { fail("Could not connect: " + e.getMessage()); }
        }, "connector").start();
    }

    private void fail(String msg) {
        SwingUtilities.invokeLater(() -> { setStatus(msg, Theme.BAD); connectBtn.setEnabled(true); });
    }

    private void setStatus(String s, Color c) { status.setText("<html><center>" + s + "</center></html>"); status.setForeground(c); }

    private void submitGuess() {
        String g = guessField.getText().trim();
        if (g.isEmpty() || client == null || !guessField.isEnabled()) return;
        if (mode.equals("NUMBER") && !g.matches("\\d{1,3}")) { setHint("Enter a whole number between 1 and 100.", Theme.BAD); return; }
        if (mode.equals("WORD") && !g.matches("[A-Za-z]+")) { setHint("Letters only, please.", Theme.BAD); return; }
        client.guess(g);
        guessField.setText("");
    }

    private void setHint(String s, Color c) { hintLbl.setText(s); hintLbl.setForeground(c); }

    private void setGuessEnabled(boolean on) {
        guessField.setEnabled(on);
        guessBtn.setEnabled(on);
        if (on) guessField.requestFocusInWindow();
    }

    // ------------------------------------------------------------------ messages from the server

    @Override public void onMessage(String type, String[] f) { SwingUtilities.invokeLater(() -> handle(type, f)); }

    @Override public void onClosed(String reason) {
        SwingUtilities.invokeLater(() -> {
            if (!joined) { if (!connectBtn.isEnabled()) { setStatus(reason, Theme.BAD); connectBtn.setEnabled(true); } return; }
            joined = false;
            JOptionPane.showMessageDialog(this, reason + "\nYou have been returned to the connect screen.", "Disconnected", JOptionPane.WARNING_MESSAGE);
            connectBtn.setEnabled(true);
            setStatus(" ", Theme.MUTED);
            cards.show(root, "connect");
        });
    }

    private void handle(String type, String[] f) {
        switch (type) {
            case "WELCOME":
                joined = true; myName = f[1]; chatArea.setText("");
                setTitle("GuessArena - " + myName);
                cards.show(root, "lobby");
                break;
            case "ERR":
                if (!joined) { setStatus(f[1], Theme.BAD); connectBtn.setEnabled(true); } else chat("! " + f[1]);
                break;
            case "INFO": chat("* " + f[1]); break;
            case "CHAT": chat(f[1] + ": " + f[2]); break;
            case "LOBBY":
                lobbyModel.clear();
                if (f.length > 1 && !f[1].isEmpty()) for (String s : f[1].split(";")) lobbyModel.addElement("   " + s.split(":")[0] + (s.split(":")[0].equals(myName) ? "  (you)" : ""));
                break;
            case "START": mode = f[1]; resultLbl.setText(" "); rankModel.setRowCount(0); break;
            case "ROUND":
                mode = f[3];
                roundLbl.setText("Round " + f[1] + " of " + f[2] + "   -   " + (mode.equals("NUMBER") ? "Guess the Number" : "Unscramble the Word"));
                promptLbl.setText(mode.equals("NUMBER") ? "?  ?  ?" : f[4]);
                setHint(mode.equals("NUMBER") ? f[4] : "Type the word these letters make", Theme.MUTED);
                resultLbl.setText(" ");
                timerLbl.setText(f[5]); timerLbl.setForeground(Theme.ACCENT);
                setGuessEnabled(true);
                cards.show(root, "game");
                break;
            case "TICK":
                timerLbl.setText(f[1]);
                timerLbl.setForeground(Integer.parseInt(f[1]) <= 5 ? Theme.BAD : Theme.ACCENT);
                break;
            case "HINT": setHint(f[1], Theme.ACCENT); break;
            case "ROUNDEND":
                setGuessEnabled(false);
                if (f[1].equals("-")) { resultLbl.setForeground(Theme.BAD); resultLbl.setText("Time's up! The answer was " + f[2]); }
                else { resultLbl.setForeground(Theme.GOOD); resultLbl.setText(f[1] + (f[1].equals(myName) ? " (you!)" : "") + " got it: " + f[2] + "   +" + f[3] + " pts"); }
                promptLbl.setText(f[2].toUpperCase());
                setHint("Next round starting soon...", Theme.MUTED);
                break;
            case "SCORES": fillRanking(rankModel, f[1]); break;
            case "GAMEOVER":
                setGuessEnabled(false);
                winnerLbl.setText(f[1].equals("-") ? "No winner this time" : "Winner: " + f[1] + (f[1].equals(myName) ? "  - that's you!" : ""));
                fillRanking(overModel, f[2]);
                cards.show(root, "over");
                break;
            default: break;
        }
    }

    private void chat(String s) { chatArea.append(s + "\n"); chatArea.setCaretPosition(chatArea.getDocument().getLength()); }

    /** Fills a ranking table from "name:score;name:score" (already sorted). Equal scores share a rank. */
    static void fillRanking(DefaultTableModel m, String data) {
        m.setRowCount(0);
        if (data.isEmpty()) return;
        int rank = 0, shown = 0, prev = Integer.MIN_VALUE;
        for (String s : data.split(";")) {
            String[] p = s.split(":");
            int score = Integer.parseInt(p[1]);
            shown++;
            if (score != prev) { rank = shown; prev = score; }
            m.addRow(new Object[]{rank, p[0], score});
        }
    }
}
