package wordle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Reads the Qur'anic text that ships with this project and derives the puzzle's vocabulary from it
 * at run time.
 *
 * <p>The text file is a verbatim copy from the Tanzil Project and must stay byte-identical: the
 * licence allows copying it, not changing it. Nothing derived from it is written to disk here; the
 * word list exists only in memory for the length of the run, which keeps this repository free of
 * modified copies of the text.
 */
public final class Quran {
    /** SHA-256 of the verbatim Tanzil file this project ships. Any edit to the file breaks this. */
    public static final String TEXT_SHA256 = "bf4f57b968d03f4131c070b1e285da9be0e0a108a21c910e872801ca273312c8";

    private Quran() {}

    public static String sha256(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return hex(digest.digest(Files.readAllBytes(file)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    public static boolean verbatim(Path file) throws IOException {
        return TEXT_SHA256.equals(sha256(file));
    }

    /** Every distinct five-letter word form in the text, in the puzzle's spelling. */
    public static Set<String> fiveLetterWords(Path file) throws IOException {
        Set<String> words = new LinkedHashSet<>();
        for (String verse : verses(file)) {
            for (String raw : verse.split("\\s+")) {
                String word = Wordle.normalize(raw);
                if (Wordle.playable(word)) words.add(word);
            }
        }
        return words;
    }

    /** The verse texts, in order, with the file's comment lines removed. */
    public static List<String> verses(Path file) throws IOException {
        List<String> out = new java.util.ArrayList<>();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            int first = line.indexOf('|');
            int second = first < 0 ? -1 : line.indexOf('|', first + 1);
            if (second < 0) continue;
            out.add(line.substring(second + 1));
        }
        return out;
    }

    private static String hex(byte[] bytes) {
        StringBuilder text = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) text.append(String.format("%02x", b));
        return text.toString();
    }
}
