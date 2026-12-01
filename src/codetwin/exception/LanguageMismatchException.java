package codetwin.exception;

/** Thrown when two files in different languages (for example Java and C) are compared. */
public class LanguageMismatchException extends CodeTwinException {

    private static final long serialVersionUID = 1L;

    public LanguageMismatchException(String fileA, String languageA, String fileB, String languageB) {
        super("Cannot compare " + fileA + " (" + languageA + ") with " + fileB + " (" + languageB
                + "): both files must be in the same language");
    }
}
