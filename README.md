# Quranic Wordle

A dependency-free Java engine for a five-letter word puzzle built on Qur'anic vocabulary, plus a
terminal player you can run to see it work. No Android, no network, no build tool: `javac` and
`java` are enough.

The engine decides what word belongs to a day, which guesses are acceptable, how a guess is marked,
what the keyboard should show, and what the shareable result looks like. Everything else — the
screen, the animations, the score — is yours to build.

## Requirements

- JDK 17 or newer (`java -version`)
- No third-party libraries

## Build, test, play

```bash
./build.sh                 # compiles to out/
./run.sh                   # today's word, in the terminal
./run.sh 2027-01-01        # the word for a date
./run.sh --answer          # print the answer with its reference, no playing
./test.sh                  # engine checks, exits non-zero on failure
```

Or by hand:

```bash
mkdir -p out
javac -encoding UTF-8 -d out src/wordle/*.java
java -cp out wordle.Tests
java -cp out wordle.Main
```

`data/` is read from the working directory. Point somewhere else with
`-Dwordle.data=/path/to/data`.

## Rules the engine implements

- Five letters, six tries, Arabic letters only.
- The puzzle day turns over at midnight in Mecca (`Asia/Riyadh`), so a player travelling does not
  see two different words in one day.
- Answers are played in file order and wrap around: day *n* uses `floorMod(n - EPOCH, size)`, so the
  schedule is reproducible from a date alone and never needs a server.
- Input is normalised before it is scored: diacritics and tatweel are dropped, and the alef forms
  `أ إ آ ٱ` fold to `ا`. Anything with a letter outside the puzzle's alphabet is rejected rather
  than guessed at.
- A guess is marked green (right letter, right place), yellow (in the word, wrong place) or grey.
  Repeated letters are handled the way players expect: a yellow mark is only given while the answer
  still has an unmatched copy of that letter.

## Using the engine

```java
List<String[]> answers = Main.answers(Path.of("data", "answers.tsv"));
long day = Wordle.day(Instant.now());
String answer = answers.get(Wordle.answerIndex(day, answers.size()))[0];

String guess = Wordle.normalize(rawInput);
if (!Wordle.playable(guess)) { /* ask again */ }
int[] marks = Wordle.score(answer, guess);   // Wordle.EXACT / ELSEWHERE / ABSENT
int[] keys = Wordle.keyboard(answer, played); // best state per letter, for the on-screen keyboard
String share = Wordle.share(day, answer, played); // the paste-into-chat summary
```

## Data

| File | What it is |
| --- | --- |
| `data/answers.tsv` | The puzzle answers, each with its Qur'an reference and a short gloss. |
| `data/quran-uthmani.txt` | The Qur'anic text, an unmodified verbatim copy from the Tanzil Project. Its vocabulary is read at run time, never shipped as a derived list. |
| `data/guesses.txt` | The general Arabic word list accepted as a guess. |

The engine builds the Qur'anic vocabulary in memory when it starts: every five-letter word form in
the text becomes playable, so a real Qur'anic word is always accepted. Nothing derived from the text
is written to disk, because the licence for the text allows verbatim copies only.

`data/quran-uthmani.txt` must stay byte-identical: `Tests` checks its SHA-256 and `Main` refuses to
run if the file was changed. `guesses.txt` keeps its own licence. Read `NOTICE` before you
redistribute this repository or its data.

## Licence

The code is MIT: see `LICENSE`. The data files carry the notices in `NOTICE`, which you must keep.
