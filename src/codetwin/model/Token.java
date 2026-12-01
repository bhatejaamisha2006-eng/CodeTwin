package codetwin.model;

/**
 * One meaningful piece of source code, such as "while", "total" or "+=".
 *
 * @param type what kind of token it is
 * @param text the exact text in the file
 * @param line the line number (from 1) where the token appears
 */
public record Token(TokenType type, String text, int line) {

    /**
     * The value used for comparison. All names become "ID" and all literals become "LIT",
     * so renaming a variable (sum -> total) or changing a value does not hide copying.
     */
    public String normalized() {
        return switch (type) {
            case IDENTIFIER -> "ID";
            case LITERAL -> "LIT";
            default -> text;
        };
    }
}
