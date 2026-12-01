package codetwin.engine;

import codetwin.exception.LanguageMismatchException;
import codetwin.model.ComparisonResult;
import codetwin.model.SourceFile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.IntConsumer;

/** Compares source files using their fingerprints. */
public class SimilarityEngine {

    /** Shared windows that must follow one another before lines are highlighted as copied. */
    static final int MIN_RUN = 6;

    /**
     * Similarity = shared fingerprints / fingerprints of the smaller file x 100.
     * This measures how much of the smaller file also appears in the other one, so copying
     * part of a program (two methods out of four) is still caught. Identical structure gives 100.
     */
    public ComparisonResult compare(SourceFile first, SourceFile second) throws LanguageMismatchException {
        if (!first.language().equals(second.language()))
            throw new LanguageMismatchException(first.name(), first.language(), second.name(), second.language());

        Set<String> shared = new HashSet<>(first.fingerprints().keySet());
        shared.retainAll(second.fingerprints().keySet());

        int smaller = Math.min(first.fingerprints().size(), second.fingerprints().size());
        double similarity = smaller == 0 ? 0 : 100.0 * shared.size() / smaller;
        Set<Integer> linesFirst = matchedLines(first, shared), linesSecond = matchedLines(second, shared);
        return new ComparisonResult(first, second, similarity, linesFirst, linesSecond,
                lineLinks(first, second, shared, linesFirst), lineLinks(second, first, shared, linesSecond));
    }

    /**
     * For every highlighted line of "from", the line of "to" that holds the same code, so the
     * window can jump between them. Each shared window votes for a pairing of lines, and the
     * pairing with the most votes wins (ties go to the earlier line).
     */
    private static Map<Integer, Integer> lineLinks(SourceFile from, SourceFile to, Set<String> shared,
                                                   Set<Integer> highlighted) {
        Map<Integer, Map<Integer, Integer>> votes = new HashMap<>();
        for (String window : shared) {
            int target = to.fingerprints().get(window).get(0);
            for (int start : from.fingerprints().get(window))
                for (int i = 0; i < Fingerprinter.K; i++) {
                    int line = from.tokens().get(start + i).line();
                    if (highlighted.contains(line))
                        votes.computeIfAbsent(line, key -> new TreeMap<>())
                             .merge(to.tokens().get(target + i).line(), 1, Integer::sum);
                }
        }

        Map<Integer, Integer> links = new HashMap<>();
        votes.forEach((line, candidates) -> links.put(line,
                Collections.max(candidates.entrySet(), Map.Entry.comparingByValue()).getKey()));
        return links;
    }

    /**
     * Compares every pair of files in the same language, using one thread per processor core
     * so that a large class finishes quickly. Results are sorted, most similar first.
     * progress receives a percentage from 0 to 100 as pairs complete.
     */
    public List<ComparisonResult> compareAll(List<SourceFile> files, IntConsumer progress)
            throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
        List<Future<ComparisonResult>> pending = new ArrayList<>();
        try {
            for (int i = 0; i < files.size(); i++)
                for (int j = i + 1; j < files.size(); j++) {
                    SourceFile first = files.get(i), second = files.get(j);
                    if (first.language().equals(second.language()))
                        pending.add(pool.submit(() -> compare(first, second)));
                }

            List<ComparisonResult> results = new ArrayList<>();
            for (Future<ComparisonResult> future : pending) {
                try {
                    results.add(future.get());
                } catch (ExecutionException e) {
                    throw new IllegalStateException("Comparison failed", e.getCause());
                }
                progress.accept(100 * results.size() / pending.size());
            }
            results.sort(Comparator.comparingDouble(ComparisonResult::similarity).reversed());
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    /**
     * Line numbers covered by copied code, in ascending order. A single shared window can be a
     * coincidence (many programs start a loop the same way), so lines are only marked where
     * at least MIN_RUN shared windows follow one another without a break.
     */
    private static Set<Integer> matchedLines(SourceFile file, Set<String> shared) {
        int windows = Math.max(file.tokens().size() - Fingerprinter.K + 1, 0);
        boolean[] isShared = new boolean[windows];
        for (String window : shared)
            for (int start : file.fingerprints().get(window))
                isShared[start] = true;

        Set<Integer> lines = new TreeSet<>();
        int runStart = 0;
        for (int i = 0; i <= windows; i++) {
            if (i < windows && isShared[i])
                continue;                                    /* the run of shared windows goes on */
            if (i - runStart >= MIN_RUN)
                for (int token = runStart; token < i - 1 + Fingerprinter.K; token++)
                    lines.add(file.tokens().get(token).line());
            runStart = i + 1;
        }
        return lines;
    }
}
