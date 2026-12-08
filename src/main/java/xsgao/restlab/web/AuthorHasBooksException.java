package xsgao.restlab.web;

/**
 * Thrown when deleting an author that still owns books; mapped to HTTP 409.
 *
 * <p>Distinguishes a referential-integrity conflict from a missing resource.
 */
public class AuthorHasBooksException extends RuntimeException {

    public AuthorHasBooksException(String message) {
        super(message);
    }
}
