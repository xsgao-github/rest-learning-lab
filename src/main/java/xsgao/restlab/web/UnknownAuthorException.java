package xsgao.restlab.web;

/**
 * Thrown when a book references an author that does not exist.
 *
 * <p>Mapped to {@code 400 Bad Request}: the request is syntactically valid but
 * points at a resource that cannot be resolved.
 */
public class UnknownAuthorException extends RuntimeException {

    public UnknownAuthorException(String message) {
        super(message);
    }
}
