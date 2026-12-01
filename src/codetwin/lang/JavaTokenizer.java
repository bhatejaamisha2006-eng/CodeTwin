package codetwin.lang;

import java.util.Set;

/** Tokenizer for Java source files. */
public class JavaTokenizer extends Tokenizer {

    private static final Set<String> KEYWORDS = Set.of(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class", "const",
        "continue", "default", "do", "double", "else", "enum", "extends", "final", "finally", "float",
        "for", "goto", "if", "implements", "import", "instanceof", "int", "interface", "long", "native",
        "new", "package", "private", "protected", "public", "return", "short", "static", "strictfp",
        "super", "switch", "synchronized", "this", "throw", "throws", "transient", "try", "void",
        "volatile", "while", "var", "record", "true", "false", "null"
    );

    @Override
    public String languageName() {
        return "Java";
    }

    @Override
    protected Set<String> keywords() {
        return KEYWORDS;
    }

    /** Package and import lines are shared by most submissions, so they are not compared. */
    @Override
    protected boolean isIgnoredLine(String trimmedLine) {
        return trimmedLine.startsWith("import ") || trimmedLine.startsWith("package ");
    }
}
