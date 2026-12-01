package codetwin.exception;

/** Base class for every problem CodeTwin reports to the user. */
public class CodeTwinException extends Exception {

    private static final long serialVersionUID = 1L;

    public CodeTwinException(String message) {
        super(message);
    }
}
