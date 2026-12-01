package codetwin.lang;

import codetwin.model.Token;
import codetwin.model.TokenType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Breaks source code into tokens, skipping whitespace and comments.
 *
 * Java and C share almost the same syntax for comments, strings, numbers and operators,
 * so the scanning logic lives here once. Each language subclass only supplies what is
 * different: its keywords and the lines it ignores (imports in Java, #include in C).
 */
public abstract class Tokenizer {

    /** Longest operators first, so that ">>=" is matched before ">>" and ">". */
    private static final String[] OPERATORS = {
        ">>>=", "<<=", ">>=", ">>>", "...", "->", "::", "++", "--", "&&", "||", "==", "!=",
        "<=", ">=", "+=", "-=", "*=", "/=", "%=", "&=", "|=", "^=", "<<", ">>"
    };

    /** Name shown to the user, for example "Java". */
    public abstract String languageName();

    /** Reserved words of the language; every other word is treated as a name. */
    protected abstract Set<String> keywords();

    /** True for lines that are the same in almost every file and say nothing about copying. */
    protected abstract boolean isIgnoredLine(String trimmedLine);

    public List<Token> tokenize(String source) {
        List<Token> tokens = new ArrayList<>();
        String[] lines = source.split("\r?\n", -1);
        boolean inBlockComment = false;

        for (int index = 0; index < lines.length; index++) {
            String line = lines[index];
            int lineNumber = index + 1;
            if (!inBlockComment && isIgnoredLine(line.trim()))
                continue;

            int i = 0;
            while (i < line.length()) {
                if (inBlockComment) {
                    int end = line.indexOf("*/", i);
                    if (end < 0)
                        break;
                    inBlockComment = false;
                    i = end + 2;
                    continue;
                }

                char c = line.charAt(i);
                if (Character.isWhitespace(c)) {
                    i++;
                } else if (line.startsWith("//", i)) {
                    break;                                   /* rest of the line is a comment */
                } else if (line.startsWith("/*", i)) {
                    inBlockComment = true;
                    i += 2;
                } else if (c == '"' || c == '\'') {
                    int end = endOfQuoted(line, i);
                    tokens.add(new Token(TokenType.LITERAL, line.substring(i, end), lineNumber));
                    i = end;
                } else if (Character.isDigit(c)) {
                    int end = i;
                    while (end < line.length()
                            && (Character.isLetterOrDigit(line.charAt(end)) || line.charAt(end) == '.' || line.charAt(end) == '_'))
                        end++;
                    tokens.add(new Token(TokenType.LITERAL, line.substring(i, end), lineNumber));
                    i = end;
                } else if (Character.isJavaIdentifierStart(c)) {
                    int end = i + 1;
                    while (end < line.length() && Character.isJavaIdentifierPart(line.charAt(end)))
                        end++;
                    String word = line.substring(i, end);
                    TokenType type = keywords().contains(word) ? TokenType.KEYWORD : TokenType.IDENTIFIER;
                    tokens.add(new Token(type, word, lineNumber));
                    i = end;
                } else {
                    String symbol = matchSymbol(line, i);
                    tokens.add(new Token(TokenType.SYMBOL, symbol, lineNumber));
                    i += symbol.length();
                }
            }
        }
        return tokens;
    }

    /** Returns the index just after the closing quote, skipping escaped characters such as \". */
    private static int endOfQuoted(String line, int start) {
        char quote = line.charAt(start);
        int i = start + 1;
        while (i < line.length()) {
            char c = line.charAt(i);
            if (c == '\\')
                i += 2;
            else if (c == quote)
                return i + 1;
            else
                i++;
        }
        return line.length();                                /* unterminated: take the rest of the line */
    }

    private static String matchSymbol(String line, int start) {
        for (String operator : OPERATORS)
            if (line.startsWith(operator, start))
                return operator;
        return String.valueOf(line.charAt(start));
    }
}
