package wordle;

import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

/**
 * The rules of the Quranic five-letter word puzzle: orthography, scoring, keyboard state and the
 * daily answer schedule. Pure Java, no Android, no network, no clock of its own: every entry point
 * takes the value it needs so the engine stays testable.
 */
public final class Wordle {
    public static final int WIDTH = 5;
    public static final int LIMIT = 6;

    /** Day 0 of the schedule. Answers repeat in file order after the list is exhausted. */
    public static final long EPOCH = LocalDate.of(2026, 12, 25).toEpochDay();

    /** The puzzle counts days in Mecca time so the word turns over at local midnight. */
    public static final ZoneId ZONE = ZoneId.of("Asia/Riyadh");

    /** Letters the puzzle recognises. Order is the on-screen keyboard order. */
    public static final String LETTERS = "ابتثجحخدذرزسشصضطظعغفقكلمنهويىةءؤئ";

    public static final int ABSENT = 1;
    public static final int ELSEWHERE = 2;
    public static final int EXACT = 3;

    private Wordle() {}

    /** The puzzle day number for an instant. */
    public static long day(Instant moment) {
        return moment.atZone(ZONE).toLocalDate().toEpochDay();
    }

    /** The puzzle day number for a calendar date in Mecca time. */
    public static long day(LocalDate date) {
        return date.toEpochDay();
    }

    /** Which answer is played on a given day, wrapping around the answer list. */
    public static int answerIndex(long day, int size) {
        if (size <= 0) throw new IllegalArgumentException("empty answer list");
        return (int) Math.floorMod(day - EPOCH, (long) size);
    }

    /**
     * Puzzle spelling only: drops diacritics and tatweel, folds the alef and wasla forms, and
     * rejects anything with a character the puzzle does not use. This never touches Quran text;
     * it only decides whether a typed word can be played.
     */
    public static String normalize(String raw) {
        if (raw == null) return "";
        StringBuilder word = new StringBuilder();
        String source = Normalizer.normalize(raw, Normalizer.Form.NFC);
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '\u0640' || Character.getType(c) == Character.NON_SPACING_MARK) continue;
            // Qur'anic annotation marks (waqf signs, small high letters, sajdah marks) are not letters.
            if (c >= '\u0610' && c <= '\u061A' || c >= '\u06D6' && c <= '\u06ED' || c >= '\u08D3' && c <= '\u08FF') continue;
            if (c == '\u0623' || c == '\u0625' || c == '\u0622' || c == '\u0671') c = '\u0627';
            if (LETTERS.indexOf(c) < 0) return "";
            word.append(c);
        }
        return word.toString();
    }

    public static boolean playable(String word) {
        return word != null && word.length() == WIDTH;
    }

    /**
     * Marks one guess against the answer. Repeats are handled the way players expect: a letter is
     * only marked "elsewhere" while the answer still has an unmatched copy of it.
     */
    public static int[] score(String answer, String guess) {
        if (answer == null || guess == null || answer.length() != WIDTH || guess.length() != WIDTH) {
            throw new IllegalArgumentException("width");
        }
        for (int i = 0; i < WIDTH; i++) {
            if (LETTERS.indexOf(answer.charAt(i)) < 0 || LETTERS.indexOf(guess.charAt(i)) < 0) {
                throw new IllegalArgumentException("letters");
            }
        }
        int[] result = new int[WIDTH];
        int[] remaining = new int[LETTERS.length()];
        for (int i = 0; i < WIDTH; i++) {
            if (answer.charAt(i) == guess.charAt(i)) result[i] = EXACT;
            else remaining[LETTERS.indexOf(answer.charAt(i))]++;
        }
        for (int i = 0; i < WIDTH; i++) {
            if (result[i] == EXACT) continue;
            int letter = LETTERS.indexOf(guess.charAt(i));
            if (remaining[letter] > 0) {
                result[i] = ELSEWHERE;
                remaining[letter]--;
            } else {
                result[i] = ABSENT;
            }
        }
        return result;
    }

    /** Best known state for every keyboard letter across the guesses so far. */
    public static int[] keyboard(String answer, List<String> guesses) {
        int[] keys = new int[LETTERS.length()];
        for (String guess : guesses) {
            int[] status = score(answer, guess);
            for (int i = 0; i < WIDTH; i++) {
                int k = LETTERS.indexOf(guess.charAt(i));
                keys[k] = Math.max(keys[k], status[i]);
            }
        }
        return keys;
    }

    /** One row of the shareable result: one square per letter. */
    public static String squares(String answer, String guess) {
        StringBuilder row = new StringBuilder(WIDTH);
        for (int status : score(answer, guess)) {
            row.append(status == EXACT ? "\uD83D\uDFE9" : status == ELSEWHERE ? "\uD83D\uDFE8" : "\u2B1C");
        }
        return row.toString();
    }

    /** The shareable summary, in the same shape players paste into a chat. */
    public static String share(long day, String answer, List<String> guesses) {
        boolean win = guesses.contains(answer);
        if (!win && guesses.size() != LIMIT) throw new IllegalStateException("unfinished");
        StringBuilder text = new StringBuilder("كلمة اليوم · ")
                .append(LocalDate.ofEpochDay(day))
                .append(" · ")
                .append(win ? String.valueOf(guesses.size()) : "×")
                .append("/6");
        for (String guess : guesses) {
            text.append('\n').append('\u2067').append(squares(answer, guess)).append('\u2069');
        }
        return text.toString();
    }

    /** A stable, locale-independent form for comparing guesses to the answer list. */
    public static String key(String word) {
        return normalize(word).toLowerCase(Locale.ROOT);
    }
}
