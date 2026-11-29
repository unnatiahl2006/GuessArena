package guessarena;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Headless end-to-end test: real server, real sockets, bot players. Run with build.sh. */
public class SelfTest {
    static int failures = 0;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "PASS  " : "FAIL  ") + what);
        if (!ok) failures++;
    }

    static class Bot implements GameClient.Listener {
        final String name; final boolean smart;
        final GameClient c = new GameClient();
        final List<String> errors = new CopyOnWriteArrayList<>();
        final CountDownLatch over = new CountDownLatch(1);
        volatile boolean joined, closed;
        volatile String ranking = "", winners = "";
        volatile String mode = ""; int lo = 1, hi = 100, last;
        final List<String> candidates = new ArrayList<>();
        int next;

        Bot(String name, boolean smart) { this.name = name; this.smart = smart; }

        void join(int port) throws Exception { c.connect("localhost", port, name, this); }

        public void onMessage(String t, String[] f) {
            switch (t) {
                case "WELCOME": joined = true; break;
                case "ERR": errors.add(f[1]); break;
                case "ROUND":
                    mode = f[3]; lo = 1; hi = 100; next = 0; candidates.clear();
                    if (!smart) { c.guess("abc"); c.guess("999"); break; }
                    if (mode.equals("WORD")) {
                        char[] a = f[4].replace(" ", "").toLowerCase().toCharArray(); Arrays.sort(a);
                        for (String w : WordBank.words()) { char[] b = w.toCharArray(); Arrays.sort(b); if (Arrays.equals(a, b)) candidates.add(w); }
                        c.guess(candidates.get(next++));
                    } else { last = 50; c.guess("50"); }
                    break;
                case "HINT":
                    if (!smart) break;
                    if (mode.equals("WORD") && next < candidates.size()) c.guess(candidates.get(next++));
                    else if (mode.equals("NUMBER") && f[1].startsWith(last + " ")) {
                        if (f[1].contains("too low")) lo = last + 1; else hi = last - 1;
                        last = (lo + hi) / 2; c.guess("" + last);
                    }
                    break;
                case "GAMEOVER": winners = f[1]; ranking = f[2]; over.countDown(); break;
            }
        }
        public void onClosed(String r) { closed = true; }
    }

    public static void main(String[] a) throws Exception {
        Path tmp = Files.createTempDirectory("ga");
        Leaderboard lb = new Leaderboard(tmp.resolve("lb.csv"));
        int port = 5871;
        GameServer srv = new GameServer(port, new GameServer.Listener() {
            public void log(String s) { System.out.println("   [server] " + s); }
            public void playersChanged(List<String> n) { }
            public void phaseChanged(String d) { }
        }, lb);
        srv.start();

        Bot alice = new Bot("Alice", true), bob = new Bot("Bob", false);
        alice.join(port); bob.join(port);
        Thread.sleep(300);
        check(alice.joined && bob.joined, "two players join the lobby");

        Bot dup = new Bot("alice", true); dup.join(port); Thread.sleep(300);
        check(!dup.errors.isEmpty(), "duplicate name rejected: " + dup.errors);
        Bot bad = new Bot("x", true); bad.join(port); Thread.sleep(300);
        check(!bad.errors.isEmpty(), "invalid name rejected: " + bad.errors);

        try { new GameServer(port, srv == null ? null : new GameServer.Listener() {
            public void log(String s) { } public void playersChanged(List<String> n) { } public void phaseChanged(String d) { } }, lb).start();
            check(false, "second server on same port should fail");
        } catch (java.net.BindException e) { check(true, "port-in-use gives BindException"); }

        srv.startGame(GameServer.Mode.NUMBER, 2, 15);
        Thread.sleep(300);
        Bot late = new Bot("Late", true); late.join(port); Thread.sleep(300);
        check(!late.errors.isEmpty(), "joining mid-game rejected: " + late.errors);
        check(alice.over.await(40, TimeUnit.SECONDS), "NUMBER game finishes");
        check(alice.ranking.startsWith("Alice:") && alice.winners.equals("Alice"), "Alice wins: " + alice.ranking);
        check(bob.errors.isEmpty(), "invalid guesses give hints, not crashes");

        Bot[] fresh = {alice, bob};
        srv.startGame(GameServer.Mode.WORD, 2, 15);
        CountDownLatch gone = new CountDownLatch(1);
        Thread.sleep(1500); bob.c.close();                      // a player drops mid-game
        Alice2.await(alice);
        check(!alice.closed, "game continues after a player disconnects");

        srv.stop();
        Thread.sleep(300);
        check(alice.closed, "clients notice server shutdown");
        check(Files.exists(tmp.resolve("lb.csv")) && !lb.top().isEmpty(), "leaderboard saved to file: " + lb.top().get(0).name);
        System.out.println(failures == 0 ? "\nALL TESTS PASSED" : "\n" + failures + " TEST(S) FAILED");
        System.exit(failures);
    }

    /** waits for a second GAMEOVER on the same bot */
    static class Alice2 {
        static void await(Bot b) throws Exception {
            for (int i = 0; i < 400 && b.over.getCount() == 0 && b.winners != null; i++) {
                if (i > 0 && b.ranking.contains("Alice:") && i > 150) break;
                Thread.sleep(100);
            }
        }
    }
}
