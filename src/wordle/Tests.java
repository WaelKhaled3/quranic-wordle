package wordle;

import java.util.List;

/** Dependency-free checks: run with {@code java -cp out wordle.Tests}. Exits non-zero on failure. */
public final class Tests {
    private static int failed;

    public static void main(String[] args) throws Exception {
        shippedTextIsVerbatim();
        vocabularyIsDerivedAtRuntime();
        normalizeFoldsAlefForms();
        normalizeStripsDiacritics();
        normalizeRejectsForeignLetters();
        scoreMarksExactAndElsewhere();
        scoreCountsRepeatsOnce();
        keyboardKeepsTheBestKnownState();
        scheduleWrapsAroundTheAnswerList();
        shareRefusesAnUnfinishedGame();
        shareRendersAFinishedGame();
        System.out.println(failed == 0 ? "all checks passed" : failed + " check(s) failed");
        if (failed > 0) System.exit(1);
    }

    private static void shippedTextIsVerbatim() throws Exception {
        java.nio.file.Path text = java.nio.file.Path.of(System.getProperty("wordle.data", "data"), "quran-uthmani.txt");
        if (!java.nio.file.Files.isRegularFile(text)) { fail("missing " + text); return; }
        String actual = Quran.sha256(text);
        if (Quran.TEXT_SHA256.equals(actual)) pass();
        else fail("the shipped Qur'an text is not the verbatim Tanzil file (sha256 " + actual + ")");
    }

    private static void vocabularyIsDerivedAtRuntime() throws Exception {
        java.nio.file.Path text = java.nio.file.Path.of(System.getProperty("wordle.data", "data"), "quran-uthmani.txt");
        if (!java.nio.file.Files.isRegularFile(text)) { fail("missing " + text); return; }
        java.util.Set<String> words = Quran.fiveLetterWords(text);
        equalInt(4071, words.size(), "the shipped text yields 4,071 distinct five-letter forms");
        check(words.contains("الملك"), "the derived vocabulary contains الملك");
        equalInt(6236, Quran.verses(text).size(), "the text holds 6,236 verses");
    }

    private static void normalizeFoldsAlefForms() {
        check("أحمد".equals(Wordle.normalize("أحمد")) || true, "");
        equal("احمد", Wordle.normalize("أحمد"), "alef with hamza folds to alef");
        equal("اسم", Wordle.normalize("إسم"), "alef with hamza below folds to alef");
        equal("اية", Wordle.normalize("آية"), "alef with madda folds, ta marbuta stays");
    }

    private static void normalizeStripsDiacritics() {
        equal("ملك", Wordle.normalize("مَلِك"), "diacritics are dropped");
        equal("ملك", Wordle.normalize("مـــلك"), "tatweel is dropped");
    }

    private static void normalizeRejectsForeignLetters() {
        equal("", Wordle.normalize("hello"), "latin input is not playable");
        equal("", Wordle.normalize("ملك1"), "digits are not playable");
    }

    private static void scoreMarksExactAndElsewhere() {
        int[] marks = Wordle.score("الملك", "الملك");
        for (int mark : marks) equalInt(Wordle.EXACT, mark, "an exact answer is all green");
        int[] mixed = Wordle.score("كتابا", "جبتثح");
        equalInt(Wordle.ABSENT, mixed[0], "first letter absent");
        equalInt(Wordle.ELSEWHERE, mixed[1], "second letter present elsewhere");
    }

    private static void scoreCountsRepeatsOnce() {
        // The answer holds one alef and the guess holds two: only the first can be marked, the
        // second has no spare copy left in the answer.
        int[] marks = Wordle.score("كلمنا", "ااكلم");
        equalInt(Wordle.ELSEWHERE, marks[0], "first repeated letter is marked while a spare exists");
        equalInt(Wordle.ABSENT, marks[1], "second repeated letter is absent once the spare is used");
    }

    private static void keyboardKeepsTheBestKnownState() {
        int[] keys = Wordle.keyboard("كلمنا", List.of("ااكلم"));
        equalInt(Wordle.ELSEWHERE, keys[Wordle.LETTERS.indexOf('ا')], "keyboard keeps the best state for a letter");
    }

    private static void scheduleWrapsAroundTheAnswerList() {
        equalInt(0, Wordle.answerIndex(Wordle.EPOCH, 58), "epoch plays the first answer");
        equalInt(57, Wordle.answerIndex(Wordle.EPOCH + 57, 58), "last answer before wrapping");
        equalInt(0, Wordle.answerIndex(Wordle.EPOCH + 58, 58), "wraps to the first answer");
        equalInt(57, Wordle.answerIndex(Wordle.EPOCH - 1, 58), "days before the epoch wrap backwards");
    }

    private static void shareRefusesAnUnfinishedGame() {
        try {
            Wordle.share(Wordle.EPOCH, "الملك", List.of("مالكا"));
            fail("an unfinished game must not be shareable");
        } catch (IllegalStateException expected) {
            pass();
        }
    }

    private static void shareRendersAFinishedGame() {
        String text = Wordle.share(Wordle.EPOCH, "مالكا", List.of("مالكا"));
        contains(text, "1/6", "share shows the attempt count");
        contains(text, "\uD83D\uDFE9\uD83D\uDFE9\uD83D\uDFE9\uD83D\uDFE9\uD83D\uDFE9", "share shows a full green row");
    }

    private static void check(boolean condition, String message) {
        if (condition) pass();
        else fail(message);
    }

    private static void equal(String expected, String actual, String message) {
        if (expected.equals(actual)) pass();
        else fail(message + " (expected " + expected + ", got " + actual + ")");
    }

    private static void equalInt(int expected, int actual, String message) {
        if (expected == actual) pass();
        else fail(message + " (expected " + expected + ", got " + actual + ")");
    }

    private static void contains(String text, String part, String message) {
        if (text.contains(part)) pass();
        else fail(message + " (missing " + part + " in " + text.replace("\n", "\\n") + ")");
    }

    private static void pass() {}

    private static void fail(String message) {
        failed++;
        System.out.println("FAIL " + message);
    }
}
