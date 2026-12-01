package codetwin.model;

import java.util.Map;
import java.util.Set;

/** The outcome of comparing two source files. */
public class ComparisonResult {

    private final SourceFile first;
    private final SourceFile second;
    private final double similarity;
    private final Set<Integer> matchedLinesFirst;
    private final Set<Integer> matchedLinesSecond;
    private final Map<Integer, Integer> linksFirstToSecond;
    private final Map<Integer, Integer> linksSecondToFirst;

    public ComparisonResult(SourceFile first, SourceFile second, double similarity,
                            Set<Integer> matchedLinesFirst, Set<Integer> matchedLinesSecond,
                            Map<Integer, Integer> linksFirstToSecond, Map<Integer, Integer> linksSecondToFirst) {
        this.first = first;
        this.second = second;
        this.similarity = similarity;
        this.matchedLinesFirst = Set.copyOf(matchedLinesFirst);
        this.matchedLinesSecond = Set.copyOf(matchedLinesSecond);
        this.linksFirstToSecond = Map.copyOf(linksFirstToSecond);
        this.linksSecondToFirst = Map.copyOf(linksSecondToFirst);
    }

    public SourceFile first() {
        return first;
    }

    public SourceFile second() {
        return second;
    }

    /** Similarity from 0 to 100: shared fingerprints divided by the smaller file's fingerprints. */
    public double similarity() {
        return similarity;
    }

    public Set<Integer> matchedLinesFirst() {
        return matchedLinesFirst;
    }

    public Set<Integer> matchedLinesSecond() {
        return matchedLinesSecond;
    }

    /** For a highlighted line of the first file, the matching line of the second file. */
    public Map<Integer, Integer> linksFirstToSecond() {
        return linksFirstToSecond;
    }

    public Map<Integer, Integer> linksSecondToFirst() {
        return linksSecondToFirst;
    }

    /** Percentage of the first file's code lines that also appear in the second file. */
    public double percentLinesMatchedFirst() {
        return percent(matchedLinesFirst.size(), first.codeLineCount());
    }

    public double percentLinesMatchedSecond() {
        return percent(matchedLinesSecond.size(), second.codeLineCount());
    }

    public Verdict verdict() {
        return Verdict.forScore(similarity);
    }

    private static double percent(long part, long whole) {
        return whole == 0 ? 0 : 100.0 * part / whole;
    }
}
