package guessarena;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Thin network layer for one player: connects, sends lines, and reports server messages to a listener. */
public class GameClient {
    public interface Listener {
        /** Called on the reader thread. f[0] is the message type, the rest are its fields. */
        void onMessage(String type, String[] f);
        void onClosed(String reason);
    }

    private Socket socket;
    private PrintWriter out;
    private volatile boolean closing;

    public void connect(String host, int port, String name, Listener l) throws IOException {
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, port), 5000);     // 5 s connect timeout
        socket = s;
        out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
        BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
        out.println("JOIN|" + name);
        Thread t = new Thread(() -> {
            String reason = "The server closed the connection.";
            try {
                String line;
                while ((line = in.readLine()) != null) {
                    String[] f = line.split("\\|", -1);
                    l.onMessage(f[0], f);
                }
            } catch (IOException e) {
                reason = "Connection lost: " + e.getMessage();
            }
            if (!closing) l.onClosed(reason);
        }, "client-reader");
        t.setDaemon(true);
        t.start();
    }

    public void send(String line) {
        if (out != null) out.println(line.replace('\n', ' ').replace('\r', ' '));
    }

    public void guess(String text) { send("GUESS|" + text.replace('|', ' ')); }
    public void chat(String text) { send("CHAT|" + text); }

    public void close() {
        closing = true;
        try {
            if (out != null) out.println("QUIT");
            if (socket != null) socket.close();
        } catch (IOException ignored) { }
    }
}
