# CodeTwin – Source Code Plagiarism Checker

A Java desktop application that detects copied programming assignments. It compares Java or
C source files and is not fooled by renamed variables, changed values, added comments,
different spacing or reordered methods.

## What it does

| Feature | How to use it |
|---|---|
| Compare two files | **Compare two files** tab → choose File A and File B → **Compare**. Shows a similarity %, a verdict and both files side by side with copied lines highlighted. |
| Check a whole class | **Check a folder** tab → choose a folder of submissions → **Run check**. Compares every pair, sorts the most similar first and colours each row by verdict. Double-click a row to see the matching code. |
| Export a report | **Export CSV report…** saves all results as a spreadsheet. |
| Handles bad input | Unsupported files (.txt, .py), files with too little code and Java-vs-C comparisons are reported with a clear message instead of crashing. |

### Interactive features

- **Animated gauge** – the score sweeps round a dial coloured green, orange or red.
- **Drag and drop** – drop a file onto either code pane (or two files at once) and it compares
  immediately; drop a folder onto the *Check a folder* tab and the check starts by itself.
- **Click to jump** – click any red line and the other file scrolls to the matching code and
  flashes it. This works even when methods were reordered.
- **Live filters** – a *Minimum similarity* slider and a *Search name* box update the table as you
  move or type, with a count of the pairs shown.
- **Class heatmap** – every student against every other in a coloured grid. Clusters of copying
  stand out at a glance; hover for the score, click a cell to open the pair.
- **Shortcuts and tips** – ⌘/Ctrl + Enter compares, *⇄ Swap* exchanges the two files, and every row,
  cell and red line has a hover tooltip.

**Verdicts:** 80% or more = *Likely copied* (red), 50–80% = *Suspicious* (orange), below 50% = *Looks original* (green).

## Website version

CodeTwin also runs as a website, using the same checking engine.

```sh
./run-web.sh            # then open http://localhost:8080   (Windows: run-web.bat)
```

- **Compare two files:** drop or paste two files; animated gauge, side-by-side code, click a red line to jump.
- **Check a class:** drop many files or a whole folder; sortable table, live search and similarity slider,
  colour heatmap, click any pair to open it, download a CSV report.
- **Try a sample** buttons load the demo submissions, so visitors need no files of their own.

Backend: the JDK's built-in `com.sun.net.httpserver.HttpServer` with a thread pool, so no libraries are needed.

| Address | What it does |
|---|---|
| `POST /api/compare` | `{"first": {name, code}, "second": {name, code}}` → score, verdict, lines and jump links |
| `POST /api/check` | `{"files": [{name, code}, ...]}` (2–80 files) → every pair, plus skipped files with reasons |
| `GET /api/samples` | the demo submissions |
| `GET /` | the web page (`src/codetwin/web/static/`) |

Uploads are limited to 5 MB, file names are reduced to their last part, and nothing is saved on the server.

**Putting it online:** the `Dockerfile` runs the website on any host that supports Docker (for example
Render, Railway or Fly.io). The host sets the `PORT` variable and the server uses it.

## How it works (in 4 steps)

1. **Tokenize** – each file is broken into tokens (keywords, names, values, symbols). Comments,
   whitespace, `import` lines and `#include` lines are thrown away.
2. **Normalize** – every name becomes `ID` and every value becomes `LIT`. So `sum += marks[i];`
   and `total += scores[k];` both become `ID += ID [ ID ] ;`.
3. **Fingerprint** – every window of 10 consecutive normalized tokens is stored in a `HashMap`.
4. **Compare** – similarity = shared fingerprints ÷ fingerprints of the smaller file × 100.
   Lines are highlighted only where at least 6 shared windows follow one another, so short
   coincidences (two programs that both start a `for` loop) are not marked as copied.

## Java concepts used (for the evaluation)

| # | Concept | Where to show it |
|---|---|---|
| 1 | **OOP – inheritance, abstraction and polymorphism** | `lang/Tokenizer.java` is an abstract class with the shared scanning logic. `JavaTokenizer` and `CTokenizer` extend it and override `keywords()` and `isIgnoredLine()`. `TokenizerFactory.forFile()` returns a `Tokenizer`, and the rest of the program never needs to know which language it is. |
| 2 | **Collections framework** | `engine/Fingerprinter.java` builds a `HashMap<String, List<Integer>>` of fingerprints. `SimilarityEngine.compare()` uses `HashSet.retainAll()` to find shared fingerprints and a `TreeSet` for sorted line numbers. Results are sorted with a `Comparator`. |
| 3 | **Exception handling (with custom exceptions)** | `exception/` has `CodeTwinException` and three subclasses. `FileLoader.load()` throws them; `ComparePanel.compare()` catches them and shows a message. `FileLoader.loadFolder()` catches per file, so one bad file does not stop the whole check. |
| 4 | **File I/O** | `io/FileLoader.java` reads files and walks folders with `java.nio.file` (`Files.readString`, `Files.walk`). `io/ReportWriter.java` writes the CSV with a `BufferedWriter` in try-with-resources. |
| 5 | **Multithreading** | `SimilarityEngine.compareAll()` compares pairs in parallel with an `ExecutorService` thread pool. `FolderPanel.runCheck()` uses a `SwingWorker` so the window does not freeze. `WebServer` serves up to 8 visitors at once with a thread pool. |
| 6 | **Networking (website)** | `web/WebServer.java` starts an HTTP server. `web/ApiHandler.java` is an abstract class; `CompareHandler`, `CheckHandler` and `SamplesHandler` extend it (inheritance again). `Json.java` reads and writes JSON by hand. |

Also used: records (`Token`, `FolderScan`), enums (`TokenType`, `Verdict`), switch expressions,
lambdas, and Swing (`JFrame`, `JTabbedPane`, `JTable`, `JTextArea` highlighting).

## Run it

Needs **JDK 17 or newer** (built and tested with JDK 21).

```sh
./run.sh                                                   # open the window
./run.sh samples/class_lab3/Aarav.java samples/class_lab3/Diya.java   # compare in the terminal
./run.sh --folder samples/class_lab3                       # check a folder in the terminal
./test.sh                                                  # run the 25 automated checks
```

On Windows: double-click `run.bat` (JDK must be on the PATH).

## Sample data

`samples/class_lab3/` is a pretend lab submission folder:

| File | What it is | Expected result |
|---|---|---|
| Aarav.java | Original work | – |
| Diya.java | Aarav's code with every name changed, comments added, braces moved | 100% – Likely copied |
| Kabir.java | Aarav's code with names changed and methods reordered | 89% – Likely copied |
| Sneha.java | Copied 2 of Aarav's methods, wrote the rest herself | 55% – Suspicious |
| Meera.java, Rohan.java | Independent solutions | under 10% – Looks original |
| Empty.java | Almost no code | Skipped with a message |
| notes.txt | Not source code | Ignored |

`samples/c_programs/` has a C stack program, a disguised copy (100%) and an unrelated queue program (2%).

## Project structure

```
src/codetwin/
  Main.java                 starts the window, or runs in the terminal with arguments
  model/                    Token, TokenType, SourceFile, ComparisonResult, Verdict
  lang/                     Tokenizer (abstract), JavaTokenizer, CTokenizer, TokenizerFactory
  engine/                   Fingerprinter, SimilarityEngine
  io/                       FileLoader, FolderScan, ReportWriter
  exception/                CodeTwinException and its subclasses
  ui/                       MainWindow, ComparePanel, FolderPanel, SideBySidePanel, CodeView,
                            GaugePanel, HeatmapPanel, FileDropHandler, Theme
  web/                      WebServer, ApiHandler (abstract) and its Compare/Check/Samples subclasses,
                            StaticHandler, Json, Uploads, RequestException
  web/static/               index.html, style.css, app.js – the web page
test/codetwin/SelfTest.java 25 automated checks
samples/                    demo submissions
```

## Known limitations

- Shared boilerplate such as the `public static void main(String[] args)` header can be
  highlighted in two independent files; the similarity score and verdict are not affected much.
- Only Java and C are supported. Copying that changes the program's logic (for example
  replacing a `for` loop with a `while` loop) lowers the score.
- Each pair is compared independently; a very large class (hundreds of files) means tens of
  thousands of pairs, which is fine with the thread pool but not instant.

## Suggested split for a group of 3–4

| Member | Owns | Concept to explain |
|---|---|---|
| 1 | `lang/` – tokenizers | OOP: abstract class, inheritance, polymorphism |
| 2 | `engine/` – fingerprints and scoring | Collections: HashMap, HashSet, TreeSet, Comparator |
| 3 | `io/` and `exception/` | File I/O and custom exception handling |
| 4 | `ui/` – window, gauge, heatmap, drag and drop | Multithreading with SwingWorker and ExecutorService; event handling |

**Extension ideas a member can build themselves:** add a `PythonTokenizer` (new subclass,
which shows polymorphism), add an HTML report next to the CSV, or let the user change the
verdict thresholds from the window.
