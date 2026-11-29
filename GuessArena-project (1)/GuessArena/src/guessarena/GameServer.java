package guessarena;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

/**
 * Multiplayer game server. One thread accepts sockets, one thread per player reads messages,
 * and a single scheduler thread drives the round timer. All game state is guarded by "this".
 *
 * Wire protocol: one text line per message, fields separated by '|'.
 *   client -> server : JOIN|name   GUESS|text   CHAT|text   QUIT
 *   server -> client : WELCOME|name  LOBBY|a:0;b:0  START|mode|rounds|secs  ROUND|n|total|mode|prompt|secs
 *                      TICK|secsLeft  HINT|text  ROUNDEND|winner|answer|points  SCORES|a:50;b:20
 *                      GAMEOVER|winners|ranking  CHAT|from|text  INFO|text  ERR|text
 */
public class GameServer {
    public enum Mode { NUMBER, WORD }
    private enum Phase { LOBBY, ROUND, BREAK }

    public interface Listener {
        void log(String line);
        void playersChanged(List<String> names);
        void phaseChanged(String description);
    }

    public static final int MAX_PLAYERS = 10;
    private static final int BREAK_SECONDS = 4;

    private final int port;
    private final Listener ui;
    private final Random rnd = new Random();
    private final Leaderboard board;
    private final List<Handler> handlers = new CopyOnWriteArrayList<>();
    private final Map<String, Integer> scores = new LinkedHashMap<>();
    private final Map<String, Integer> attempts = new HashMap<>();
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "game-timer");
        t.setDaemon(true);
        return t;
    });

    private ServerSocket serverSocket;
    private volatile boolean running;
    private ScheduledFuture<?> tick;
    private Phase phase = Phase.LOBBY;
    private Mode mode = Mode.NUMBER;
    private int rounds, seconds, round, remaining, secret;
    private String answer = "";

    public GameServer(int port, Listener ui) {
        this(port, ui, new Leaderboard());
    }

    public GameServer(int port, Listener ui, Leaderboard board) {
        this.port = port;
        this.ui = ui;
        this.board = board;
    }

    public Leaderboard leaderboard() { return board; }

    // ------------------------------------------------------------------ lifecycle

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);            // BindException if the port is already in use
        running = true;
        Thread t = new Thread(this::acceptLoop, "accept-loop");
        t.setDaemon(true);
        t.start();
        log("Server listening on port " + port);
        ui.phaseChanged("Lobby open - waiting for players");
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket s = serverSocket.accept();
                s.setKeepAlive(true);
                new Handler(s).start();
            } catch (IOException e) {
                if (running) log("Accept error: " + e.getMessage());
            }
        }
    }

    public synchronized void stop() {
        running = false;
        if (tick != null) tick.cancel(false);
        timer.shutdownNow();
        for (Handler h : handlers) h.close();
        try { if (serverSocket != null) serverSocket.close(); } catch (IOException ignored) { }
        log("Server stopped");
    }

    private void log(String s) { ui.log(s); }

    // ------------------------------------------------------------------ joining / leaving

    private synchronized boolean tryJoin(Handler h, String name) {
        if (phase != Phase.LOBBY) { h.send("ERR|A game is already in progress. Please wait for the next one."); return false; }
        if (handlers.size() >= MAX_PLAYERS) { h.send("ERR|The lobby is full (" + MAX_PLAYERS + " players)."); return false; }
        for (Handler o : handlers) {
            if (o.name.equalsIgnoreCase(name)) { h.send("ERR|The name '" + name + "' is already taken."); return false; }
        }
        h.name = name;
        handlers.add(h);
        scores.put(name, 0);
        h.send("WELCOME|" + name);
        broadcast("INFO|" + name + " joined the lobby");
        broadcastLobby();
        log(name + " joined from " + h.sock.getInetAddress().getHostAddress());
        return true;
    }

    private synchronized void dropped(Handler h) {
        h.close();
        if (!handlers.remove(h)) return;                    // never finished joining
        log(h.name + " disconnected");
        if (phase == Phase.LOBBY) scores.remove(h.name);
        broadcast("INFO|" + h.name + " left the game");
        broadcastLobby();
        if (phase != Phase.LOBBY && handlers.isEmpty()) abortGame("All players left");
    }

    // ------------------------------------------------------------------ game flow

    public synchronized void startGame(Mode m, int rounds, int seconds) {
        if (phase != Phase.LOBBY) throw new IllegalStateException("A game is already running.");
        if (handlers.isEmpty()) throw new IllegalStateException("No players have joined yet.");
        if (rounds < 1 || seconds < 5) throw new IllegalArgumentException("Need at least 1 round and 5 seconds.");
        this.mode = m;
        this.rounds = rounds;
        this.seconds = seconds;
        this.round = 0;
        scores.clear();
        for (Handler h : handlers) scores.put(h.name, 0);
        broadcast("START|" + m + "|" + rounds + "|" + seconds);
        broadcast("SCORES|" + ranking());
        log("Game started: " + m + ", " + rounds + " rounds, " + seconds + "s each");
        beginRound();
    }

    private void beginRound() {
        round++;
        phase = Phase.ROUND;
        attempts.clear();
        remaining = seconds;
        String prompt;
        if (mode == Mode.NUMBER) {
            secret = 1 + rnd.nextInt(100);
            answer = String.valueOf(secret);
            prompt = "Guess the secret number between 1 and 100";
        } else {
            answer = WordBank.randomWord(rnd);
            prompt = WordBank.scramble(answer, rnd);
        }
        final int thisRound = round;
        broadcast("ROUND|" + round + "|" + rounds + "|" + mode + "|" + prompt + "|" + seconds);
        ui.phaseChanged("Round " + round + " of " + rounds + " (" + mode + ")");
        log("Round " + round + " - answer: " + answer);
        tick = timer.scheduleAtFixedRate(() -> onTick(thisRound), 1, 1, TimeUnit.SECONDS);
    }

    private synchronized void onTick(int forRound) {
        try {
            if (phase != Phase.ROUND || forRound != round) return;      // stale tick
            remaining--;
            broadcast("TICK|" + remaining);
            if (remaining <= 0) endRound(null, 0);
        } catch (RuntimeException e) {
            log("Timer error: " + e);
        }
    }

    private void endRound(Handler winner, int points) {
        if (tick != null) tick.cancel(false);
        phase = Phase.BREAK;
        if (winner != null) scores.merge(winner.name, points, Integer::sum);
        broadcast("ROUNDEND|" + (winner == null ? "-" : winner.name) + "|" + answer + "|" + points);
        broadcast("SCORES|" + ranking());
        log(winner == null ? "Round " + round + ": nobody guessed it" : "Round " + round + ": " + winner.name + " +" + points);
        final int thisRound = round;
        timer.schedule(() -> {
            synchronized (GameServer.this) {
                try {
                    if (phase != Phase.BREAK || thisRound != round) return;
                    if (round >= rounds) finishGame(); else beginRound();
                } catch (RuntimeException e) {
                    log("Timer error: " + e);
                }
            }
        }, BREAK_SECONDS, TimeUnit.SECONDS);
    }

    private void finishGame() {
        phase = Phase.LOBBY;
        int best = Integer.MIN_VALUE;
        for (int v : scores.values()) best = Math.max(best, v);
        List<String> winners = new ArrayList<>();
        if (best > 0) for (Map.Entry<String, Integer> e : scores.entrySet()) if (e.getValue() == best) winners.add(e.getKey());
        String w = winners.isEmpty() ? "-" : String.join(" & ", winners);
        broadcast("GAMEOVER|" + w + "|" + ranking());
        board.record(scores, winners);
        log("Game over. Winner: " + w);
        ui.phaseChanged("Game finished - back in the lobby");
        broadcastLobby();
    }

    private void abortGame(String why) {
        if (tick != null) tick.cancel(false);
        phase = Phase.LOBBY;
        scores.clear();
        log("Game aborted: " + why);
        ui.phaseChanged("Lobby open - waiting for players");
    }

    private synchronized void guess(Handler h, String text) {
        if (phase != Phase.ROUND) { h.send("HINT|No round is running right now."); return; }
        text = text.trim();
        if (text.isEmpty()) return;
        if (mode == Mode.NUMBER) {
            int g;
            try {
                g = Integer.parseInt(text);
            } catch (NumberFormatException e) {
                h.send("HINT|Please enter a whole number between 1 and 100.");
                return;
            }
            if (g < 1 || g > 100) { h.send("HINT|The number must be between 1 and 100."); return; }
            int n = attempts.merge(h.name, 1, Integer::sum);
            if (g == secret) endRound(h, points(n));
            else h.send("HINT|" + g + " is too " + (g < secret ? "low - go higher" : "high - go lower"));
        } else {
            if (!text.matches("[A-Za-z]+")) { h.send("HINT|Letters only, please."); return; }
            int n = attempts.merge(h.name, 1, Integer::sum);
            if (text.equalsIgnoreCase(answer)) endRound(h, points(n));
            else h.send("HINT|'" + text + "' is not it - try again!");
        }
    }

    private int points(int attemptsUsed) {
        return Math.max(10, 50 + remaining * 3 - (attemptsUsed - 1) * 5);   // faster + fewer tries = more points
    }

    // ------------------------------------------------------------------ helpers

    private String ranking() {
        List<Map.Entry<String, Integer>> l = new ArrayList<>(scores.entrySet());
        l.sort((a, b) -> b.getValue() - a.getValue());
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : l) sb.append(sb.length() > 0 ? ";" : "").append(e.getKey()).append(':').append(e.getValue());
        return sb.toString();
    }

    private void broadcastLobby() {
        StringBuilder sb = new StringBuilder();
        List<String> names = new ArrayList<>();
        for (Handler h : handlers) {
            sb.append(sb.length() > 0 ? ";" : "").append(h.name).append(':').append(scores.getOrDefault(h.name, 0));
            names.add(h.name);
        }
        broadcast("LOBBY|" + sb);
        ui.playersChanged(names);
    }

    private void broadcast(String msg) {
        for (Handler h : handlers) h.send(msg);
    }

    private static String clean(String s, int max) {
        s = s.replace('|', '/').replace('\r', ' ').replace('\n', ' ').trim();
        return s.length() > max ? s.substring(0, max) : s;
    }

    // ------------------------------------------------------------------ one thread per client

    private class Handler extends Thread {
        final Socket sock;
        final BufferedReader in;
        final PrintWriter out;
        volatile String name;

        Handler(Socket s) throws IOException {
            super("player-handler");
            setDaemon(true);
            sock = s;
            in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
        }

        @Override public void run() {
            try {
                sock.setSoTimeout(10_000);                          // a client must send JOIN quickly
                String first = in.readLine();
                if (first == null || !first.startsWith("JOIN|")) { send("ERR|Expected JOIN"); return; }
                String n = first.substring(5).trim();
                if (!n.matches("[A-Za-z0-9_]{2,12}")) { send("ERR|Name must be 2-12 letters, digits or _"); return; }
                if (!tryJoin(this, n)) return;
                sock.setSoTimeout(0);
                String line;
                while ((line = in.readLine()) != null) handle(line);
            } catch (IOException e) {
                /* client vanished - handled in finally */
            } finally {
                dropped(this);
                close();
            }
        }

        private void handle(String line) {
            if (line.startsWith("GUESS|")) guess(this, line.substring(6));
            else if (line.startsWith("CHAT|")) {
                String t = clean(line.substring(5), 200);
                if (!t.isEmpty()) broadcast("CHAT|" + name + "|" + t);
            } else if (line.equals("QUIT")) close();
        }

        synchronized void send(String msg) {
            out.println(msg);
            if (out.checkError()) close();
        }

        void close() {
            try { sock.close(); } catch (IOException ignored) { }
        }
    }
}
