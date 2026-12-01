package codetwin.model;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * A loaded source file: its original lines, its tokens and its fingerprints.
 *
 * Fingerprints map each sequence of K normalized tokens (for example "for ( int ID = LIT ...") to
 * the token positions where that sequence starts, so matching code can be traced back to lines.
 */
public class SourceFile {

    private final Path path;
    private final String language;
    private final List<String> lines;
    private final List<Token> tokens;
    private final Map<String, List<Integer>> fingerprints;

    public SourceFile(Path path, String language, List<String> lines, List<Token> tokens,
                      Map<String, List<Integer>> fingerprints) {
        this.path = path;
        this.language = language;
        this.lines = List.copyOf(lines);
        this.tokens = List.copyOf(tokens);
        this.fingerprints = Map.copyOf(fingerprints);
    }

    public Path path() {
        return path;
    }

    public String name() {
        return path.getFileName().toString();
    }

    public String language() {
        return language;
    }

    public List<String> lines() {
        return lines;
    }

    public List<Token> tokens() {
        return tokens;
    }

    public Map<String, List<Integer>> fingerprints() {
        return fingerprints;
    }

    /** Number of lines that contain at least one token (blank and comment-only lines excluded). */
    public long codeLineCount() {
        return tokens.stream().map(Token::line).distinct().count();
    }
}
