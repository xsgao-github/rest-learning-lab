package xsgao.restlab.web;

/** Thrown when a unique constraint (here, ISBN) would be violated; mapped to HTTP 409. */
public class DuplicateIsbnException extends RuntimeException {

    public DuplicateIsbnException(String message) {
        super(message);
    }
}
