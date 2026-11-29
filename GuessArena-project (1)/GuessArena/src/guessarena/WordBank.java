package guessarena;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Words for Word mode. Extra words can be added in ~/.guessarena/words.txt (one per line). */
public final class WordBank {
    private static final String[] DEFAULT = {
        "java", "swing", "socket", "thread", "server", "client", "packet", "string", "object", "method",
        "class", "array", "stack", "queue", "lambda", "binary", "kernel", "pixel", "cursor", "window",
        "button", "layout", "panel", "iterator", "network", "router", "domain", "cipher", "cookie", "buffer",
        "gadget", "laptop", "keyboard", "monitor", "player", "winner", "ranking", "lobby", "arena", "score",
        "planet", "rocket", "galaxy", "jungle", "desert", "island", "castle", "bridge", "garden", "monsoon",
        "camel", "tiger", "peacock", "dolphin", "falcon", "mango", "banana", "lemon", "orange", "cherry",
        "guitar", "violin", "drums", "cricket", "hockey", "chess", "puzzle", "riddle", "memory", "random"
    };
    private static List<String> cache;

    private WordBank() { }

    public static synchronized List<String> words() {
        if (cache == null) {
            Set<String> set = new LinkedHashSet<>(Arrays.asList(DEFAULT));
            Path extra = Paths.get(System.getProperty("user.home"), ".guessarena", "words.txt");
            try {
                if (Files.exists(extra)) {
                    for (String l : Files.readAllLines(extra)) {
                        String w = l.trim().toLowerCase();
                        if (w.matches("[a-z]{4,12}")) set.add(w);
                    }
                }
            } catch (IOException ignored) { /* fall back to built-in words */ }
            cache = new ArrayList<>(set);
        }
        return cache;
    }

    public static String randomWord(Random r) {
        List<String> w = words();
        return w.get(r.nextInt(w.size()));
    }

    /** Returns the letters shuffled (never equal to the word) as "T A R P". */
    public static String scramble(String word, Random r) {
        List<Character> chars = new ArrayList<>();
        for (char c : word.toCharArray()) chars.add(c);
        String out = word;
        for (int tries = 0; tries < 20 && out.equals(word); tries++) {
            Collections.shuffle(chars, r);
            StringBuilder sb = new StringBuilder();
            for (char c : chars) sb.append(c);
            out = sb.toString();
        }
        StringBuilder spaced = new StringBuilder();
        for (char c : out.toCharArray()) spaced.append(Character.toUpperCase(c)).append(' ');
        return spaced.toString().trim();
    }
}
