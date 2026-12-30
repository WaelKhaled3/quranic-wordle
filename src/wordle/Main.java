package wordle;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Terminal player for the puzzle engine.
 *
 * <pre>
 *   java -cp out wordle.Main            play today's word
 *   java -cp out wordle.Main 2027-01-01 play the word for that date
 *   java -cp out wordle.Main --answer   print today's answer and its reference
 * </pre>
 */
public final class Main {
    private static final String DATA = System.getProperty("wordle.data", "data");

    public static void main(String[] args) throws IOException {
        // Arabic output must not depend on the host default encoding.
        System.setOut(new java.io.PrintStream(new java.io.FileOutputStream(java.io.FileDescriptor.out), true, "UTF-8"));
        List<String[]> answers = answers(Path.of(DATA, "answers.tsv"));
        Path text = Path.of(DATA, "quran-uthmani.txt");
        if (!Quran.verbatim(text)) {
            System.out.println("the Qur'an text in " + DATA + " is not the verbatim file this project ships; restore it before running.");
            return;
        }
        Set<String> accepted = guesses(Path.of(DATA, "guesses.txt"));
        accepted.addAll(Quran.fiveLetterWords(text));
        if (answers.isEmpty()) {
            System.out.println("no answers found in " + DATA);
            return;
        }
        LocalDate date = LocalDate.now(Wordle.ZONE);
        boolean reveal = false;
        for (String arg : args) {
            if ("--answer".equals(arg)) reveal = true;
            else if ("--help".equals(arg) || "-h".equals(arg)) {
                System.out.println("usage: Main [--answer] [YYYY-MM-DD]");
                return;
            } else {
                try {
                    date = LocalDate.parse(arg);
                } catch (RuntimeException bad) {
                    System.out.println("not a date: " + arg);
                    return;
                }
            }
        }
        long day = Wordle.day(date);
        String[] entry = answers.get(Wordle.answerIndex(day, answers.size()));
        String answer = entry[0];
        if (reveal) {
            System.out.println(answer + " · " + entry[1] + ":" + entry[2] + " · " + entry[3]);
            return;
        }
        System.out.println("كلمة اليوم · " + date + " · ست محاولات · كلمة من خمسة حروف");
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        List<String> played = new ArrayList<>();
        while (played.size() < Wordle.LIMIT) {
            System.out.print("محاولة " + (played.size() + 1) + ": ");
            String line = in.readLine();
            if (line == null) return;
            String guess = Wordle.normalize(line);
            if (!Wordle.playable(guess)) {
                System.out.println("اكتب كلمة من خمسة حروف عربية بلا تشكيل.");
                continue;
            }
            if (!accepted.contains(guess)) {
                System.out.println("الكلمة مش بالقائمة المقبولة.");
                continue;
            }
            played.add(guess);
            System.out.println(Wordle.squares(answer, guess) + "  " + guess);
            if (guess.equals(answer)) {
                System.out.println("أحسنت في " + played.size() + " محاولات.");
                System.out.println(Wordle.share(day, answer, played));
                return;
            }
        }
        System.out.println("خلصت المحاولات. الكلمة: " + answer + " · " + entry[1] + ":" + entry[2]);
        System.out.println(Wordle.share(day, answer, played));
    }

    /** Reads answers.tsv: word, surah, ayah, gloss, with # comments allowed. */
    public static List<String[]> answers(Path file) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] parts = line.split("\t", -1);
            if (parts.length < 4) continue;
            String word = Wordle.normalize(parts[0]);
            if (!Wordle.playable(word)) continue;
            rows.add(new String[]{word, parts[1], parts[2], parts[3]});
        }
        return rows;
    }

    /** Reads guesses.txt: one accepted word per line. */
    public static Set<String> guesses(Path file) throws IOException {
        Set<String> words = new HashSet<>();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String word = Wordle.normalize(line.trim());
            if (Wordle.playable(word)) words.add(word);
        }
        return words;
    }

    /** The answer for an instant, for callers that already have a clock. */
    public static String answerAt(Instant moment, List<String[]> answers) {
        return answers.get(Wordle.answerIndex(Wordle.day(moment), answers.size()))[0];
    }
}
