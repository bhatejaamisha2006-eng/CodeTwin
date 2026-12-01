package codetwin.exception;

/** Thrown when a file has too little code to be compared meaningfully. */
public class EmptySourceException extends CodeTwinException {

    private static final long serialVersionUID = 1L;

    public EmptySourceException(String fileName, int tokenCount, int minimum) {
        super(fileName + " has too little code to compare (" + tokenCount + " tokens, at least "
                + minimum + " needed)");
    }
}
