package codetwin.engine;

import codetwin.model.Token;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns a token list into fingerprints.
 *
 * A fingerprint is a window of K consecutive normalized tokens, for example the tokens
 * "for ( int ID = LIT ; ID < ID . ID". Two files that share many windows contain the same code structure,
 * even if names, values, comments and spacing were changed.
 */
public final class Fingerprinter {

    /**
     * Window size. Smaller windows also match short, common patterns such as "return LIT ; }"
     * that appear in unrelated programs; 10 tokens keeps matches meaningful.
     */
    public static final int K = 10;

    /** Files with fewer tokens than this are too small to compare fairly. */
    public static final int MIN_TOKENS = 20;

    private Fingerprinter() {
    }

    /** Maps each window to the list of token positions where it starts. */
    public static Map<String, List<Integer>> fingerprints(List<Token> tokens) {
        Map<String, List<Integer>> result = new HashMap<>();
        for (int start = 0; start + K <= tokens.size(); start++) {
            StringBuilder window = new StringBuilder();
            for (int i = start; i < start + K; i++)
                window.append(tokens.get(i).normalized()).append(' ');
            result.computeIfAbsent(window.toString(), key -> new ArrayList<>()).add(start);
        }
        return result;
    }
}
