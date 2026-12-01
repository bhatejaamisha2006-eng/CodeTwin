package codetwin.model;

/** The kinds of token a source file is broken into. */
public enum TokenType {
    KEYWORD,     // int, for, while, return ...
    IDENTIFIER,  // variable, method and class names
    LITERAL,     // numbers, "strings" and 'c'haracters
    SYMBOL       // operators and punctuation: + == { ; ...
}
