package guessarena;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** All-time hall of fame, saved to ~/.guessarena/leaderboard.csv (file handling). */
public class Leaderboard {
    public static final class Entry {
        public final String name;
        public int wins, games, totalScore;
        Entry(String name) { this.name = name; }
    }

    private final Map<String, Entry> map = new HashMap<>();
    private final Path file;

    public Leaderboard() {
        this(Paths.get(System.getProperty("user.home"), ".guessarena", "leaderboard.csv"));
    }

    public Leaderboard(Path file) {
        this.file = file;
        load();
    }

    private synchronized void load() {
        try {
            if (!Files.exists(file)) return;
            for (String line : Files.readAllLines(file)) {
                String[] p = line.split(",");
                if (p.length != 4) continue;                       // skip damaged lines
                try {
                    Entry e = new Entry(p[0]);
                    e.wins = Integer.parseInt(p[1]);
                    e.games = Integer.parseInt(p[2]);
                    e.totalScore = Integer.parseInt(p[3]);
                    map.put(p[0], e);
                } catch (NumberFormatException ignored) { }
            }
        } catch (IOException ignored) { /* start with an empty board */ }
    }

    public synchronized void record(Map<String, Integer> scores, Collection<String> winners) {
        for (Map.Entry<String, Integer> s : scores.entrySet()) {
            Entry e = map.computeIfAbsent(s.getKey(), Entry::new);
            e.games++;
            e.totalScore += s.getValue();
            if (winners.contains(s.getKey())) e.wins++;
        }
        save();
    }

    public synchronized List<Entry> top() {
        List<Entry> l = new ArrayList<>(map.values());
        l.sort((a, b) -> a.wins != b.wins ? b.wins - a.wins : b.totalScore - a.totalScore);
        return l;
    }

    private void save() {
        try {
            Files.createDirectories(file.getParent());
            List<String> lines = new ArrayList<>();
            for (Entry e : map.values()) lines.add(e.name + "," + e.wins + "," + e.games + "," + e.totalScore);
            Files.write(file, lines);
        } catch (IOException ignored) { /* scores stay in memory if the disk is not writable */ }
    }
}
