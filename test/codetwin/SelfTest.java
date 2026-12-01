package codetwin;

import codetwin.engine.SimilarityEngine;
import codetwin.exception.EmptySourceException;
import codetwin.exception.LanguageMismatchException;
import codetwin.exception.UnsupportedFileException;
import codetwin.io.FileLoader;
import codetwin.io.FolderScan;
import codetwin.io.ReportWriter;
import codetwin.lang.JavaTokenizer;
import codetwin.model.ComparisonResult;
import codetwin.model.SourceFile;
import codetwin.model.Token;
import codetwin.model.TokenType;
import codetwin.model.Verdict;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Automated checks for CodeTwin. Run with:  ./test.sh
 * Each check prints PASS or FAIL; the program exits with 1 if any check fails.
 */
public class SelfTest {

    private static final Path LAB = Path.of("samples/class_lab3");
    private static final Path C = Path.of("samples/c_programs");
    private static final SimilarityEngine ENGINE = new SimilarityEngine();
    private static int passed, failed;

    public static void main(String[] args) throws Exception {
        tokenizerTests();
        similarityTests();
        exceptionTests();
        folderAndReportTests();
        System.out.printf("%n%d passed, %d failed%n", passed, failed);
        System.exit(failed == 0 ? 0 : 1);
    }

    private static void tokenizerTests() {
        List<Token> tokens = new JavaTokenizer().tokenize("""
                import java.util.List;   // ignored line
                int total = 10; /* block
                   comment */ String s = "a // not a comment";
                x >>= 2;
                """);
        check("import lines and comments are skipped", tokens.get(0).text().equals("int"));
        check("names normalize to ID and values to LIT",
                tokens.get(1).normalized().equals("ID") && tokens.get(3).normalized().equals("LIT"));
        check("// inside a string is part of the string",
                tokens.stream().anyMatch(t -> t.type() == TokenType.LITERAL && t.text().contains("//")));
        check("longest operator is matched (>>=)", tokens.stream().anyMatch(t -> t.text().equals(">>=")));
        check("line numbers are kept after a block comment",
                tokens.stream().filter(t -> t.text().equals("String")).findFirst().orElseThrow().line() == 3);
    }

    private static void similarityTests() throws Exception {
        check("renamed variables + comments = 100%", score(LAB.resolve("Aarav.java"), LAB.resolve("Diya.java")) == 100.0);
        check("methods reordered still >= 80%", score(LAB.resolve("Aarav.java"), LAB.resolve("Kabir.java")) >= 80);
        double partial = score(LAB.resolve("Aarav.java"), LAB.resolve("Sneha.java"));
        check("partial copy is Suspicious (50-80%)", partial >= 50 && partial < 80);
        check("independent solutions < 20%", score(LAB.resolve("Meera.java"), LAB.resolve("Rohan.java")) < 20);
        check("disguised C copy = 100%", score(C.resolve("stack_original.c"), C.resolve("stack_disguised.c")) == 100.0);
        check("different C programs < 20%", score(C.resolve("stack_original.c"), C.resolve("queue_own.c")) < 20);

        SourceFile a = FileLoader.load(LAB.resolve("Aarav.java")), b = FileLoader.load(LAB.resolve("Kabir.java"));
        check("comparison is symmetric", ENGINE.compare(a, b).similarity() == ENGINE.compare(b, a).similarity());
        check("a file compared with itself = 100%", ENGINE.compare(a, a).similarity() == 100.0);
        SourceFile diya = FileLoader.load(LAB.resolve("Diya.java"));
        ComparisonResult renamed = ENGINE.compare(a, diya);
        check("jump links: Aarav line 7 (sum += marks[i]) <-> Diya line 14 (total += scores[k])",
                renamed.linksFirstToSecond().get(7) == 14 && renamed.linksSecondToFirst().get(14) == 7);
        check("jump links follow reordered methods: Aarav line 7 -> Kabir line 24",
                ENGINE.compare(a, b).linksFirstToSecond().get(7) == 24);
        check("every highlighted line has a jump target",
                renamed.linksFirstToSecond().keySet().equals(renamed.matchedLinesFirst()));

        check("verdict thresholds", Verdict.forScore(85) == Verdict.LIKELY_COPIED
                && Verdict.forScore(50) == Verdict.SUSPICIOUS && Verdict.forScore(49.9) == Verdict.LOOKS_ORIGINAL);
    }

    private static void exceptionTests() {
        checkThrows("unsupported .txt file", UnsupportedFileException.class, () -> FileLoader.load(LAB.resolve("notes.txt")));
        checkThrows("file with too little code", EmptySourceException.class, () -> FileLoader.load(LAB.resolve("Empty.java")));
        checkThrows("missing file", java.nio.file.NoSuchFileException.class, () -> FileLoader.load(LAB.resolve("Nobody.java")));
        checkThrows("Java compared with C", LanguageMismatchException.class,
                () -> ENGINE.compare(FileLoader.load(LAB.resolve("Aarav.java")), FileLoader.load(C.resolve("queue_own.c"))));
    }

    private static void folderAndReportTests() throws Exception {
        FolderScan scan = FileLoader.loadFolder(LAB);
        check("folder: 6 files loaded, Empty.java skipped, notes.txt ignored",
                scan.files().size() == 6 && scan.skipped().size() == 1 && scan.skipped().get(0).startsWith("Empty.java"));

        List<ComparisonResult> results = ENGINE.compareAll(scan.files(), percent -> { });
        check("folder: every pair compared once (6 files -> 15 pairs)", results.size() == 15);
        check("folder: results sorted, most similar first",
                results.get(0).similarity() >= results.get(results.size() - 1).similarity());

        Path csv = Files.createTempFile("codetwin", ".csv");
        ReportWriter.writeCsv(csv, results);
        List<String> rows = Files.readAllLines(csv);
        check("CSV report has a header and one row per pair", rows.size() == 16 && rows.get(0).startsWith("File A"));
        Files.delete(csv);
    }

    private static double score(Path a, Path b) throws Exception {
        return ENGINE.compare(FileLoader.load(a), FileLoader.load(b)).similarity();
    }

    private static void check(String name, boolean condition) {
        if (condition)
            passed++;
        else
            failed++;
        System.out.println((condition ? "PASS  " : "FAIL  ") + name);
    }

    private interface Action {
        void run() throws Exception;
    }

    private static void checkThrows(String name, Class<? extends Exception> expected, Action action) {
        try {
            action.run();
            check(name + " -> " + expected.getSimpleName(), false);
        } catch (Exception e) {
            check(name + " -> " + expected.getSimpleName(), expected.isInstance(e));
        }
    }
}
