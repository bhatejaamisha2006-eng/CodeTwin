package codetwin.lang;

import java.util.Set;

/** Tokenizer for C source and header files. */
public class CTokenizer extends Tokenizer {

    private static final Set<String> KEYWORDS = Set.of(
        "auto", "break", "case", "char", "const", "continue", "default", "do", "double", "else",
        "enum", "extern", "float", "for", "goto", "if", "inline", "int", "long", "register",
        "restrict", "return", "short", "signed", "sizeof", "static", "struct", "switch", "typedef",
        "union", "unsigned", "void", "volatile", "while", "NULL"
    );

    @Override
    public String languageName() {
        return "C";
    }

    @Override
    protected Set<String> keywords() {
        return KEYWORDS;
    }

    /** Preprocessor lines such as #include <stdio.h> are shared by most submissions. */
    @Override
    protected boolean isIgnoredLine(String trimmedLine) {
        return trimmedLine.startsWith("#");
    }
}
