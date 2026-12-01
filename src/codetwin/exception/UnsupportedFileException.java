package codetwin.exception;

/** Thrown when a file is not a language CodeTwin can read (for example a .txt or .py file). */
public class UnsupportedFileException extends CodeTwinException {

    private static final long serialVersionUID = 1L;

    public UnsupportedFileException(String fileName) {
        super("Unsupported file type: " + fileName + " (only .java, .c and .h files can be checked)");
    }
}
