package guessarena;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Start screen: choose to host a game or join one. */
public class Main extends JFrame {
    public Main() {
        super("GuessArena");
        setIconImages(Logo.icons());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(Theme.BG);
        p.setBorder(new EmptyBorder(30, 50, 30, 50));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(6, 0, 6, 0);
        JLabel logo = new JLabel(new ImageIcon(Logo.render(128)));
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        p.add(logo, c);
        JLabel title = Theme.label("GuessArena", Font.BOLD, 38, Theme.TEXT);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        p.add(title, c);
        JLabel tag = Theme.label("Real-time multiplayer number & word duels", Font.PLAIN, 15, Theme.MUTED);
        tag.setHorizontalAlignment(SwingConstants.CENTER);
        p.add(tag, c);
        c.insets = new Insets(26, 0, 6, 0);
        Theme.FlatButton host = Theme.primary("Host a Game");
        Theme.FlatButton join = Theme.secondary("Join a Game");
        Theme.FlatButton help = new Theme.FlatButton("How to Play", Theme.PANEL, Theme.TEXT);
        p.add(host, c);
        c.insets = new Insets(6, 0, 6, 0);
        p.add(join, c);
        p.add(help, c);
        host.addActionListener(e -> new HostWindow().setVisible(true));
        join.addActionListener(e -> new ArenaFrame("localhost", 5050).setVisible(true));
        help.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "1. One person clicks 'Host a Game' and starts the server.\n"
              + "2. Everyone else clicks 'Join a Game', types the host's IP address and a name.\n"
              + "3. The host picks the game (number or word), rounds and timer, then clicks Start Game.\n"
              + "4. Number mode: guess 1-100, you get 'too high / too low' hints.\n"
              + "   Word mode: unscramble the letters.\n"
              + "5. First correct answer wins the round. Faster + fewer tries = more points.\n"
              + "6. After the last round the winner is announced.",
                "How to Play", JOptionPane.INFORMATION_MESSAGE));
        setContentPane(p);
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}
