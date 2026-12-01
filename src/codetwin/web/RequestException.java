package codetwin.web;

/** A request the server cannot accept, with the HTTP status code to answer with. */
class RequestException extends Exception {

    private static final long serialVersionUID = 1L;

    private final int status;

    RequestException(int status, String message) {
        super(message);
        this.status = status;
    }

    int status() {
        return status;
    }
}
