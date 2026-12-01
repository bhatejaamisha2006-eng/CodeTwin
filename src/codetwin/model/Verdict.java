package codetwin.model;

/** How suspicious a similarity score is. */
public enum Verdict {
    LIKELY_COPIED("Likely copied", 80),
    SUSPICIOUS("Suspicious", 50),
    LOOKS_ORIGINAL("Looks original", 0);

    private final String label;
    private final double minimumScore;

    Verdict(String label, double minimumScore) {
        this.label = label;
        this.minimumScore = minimumScore;
    }

    public String label() {
        return label;
    }

    public static Verdict forScore(double similarity) {
        for (Verdict verdict : values())
            if (similarity >= verdict.minimumScore)
                return verdict;
        return LOOKS_ORIGINAL;
    }
}
