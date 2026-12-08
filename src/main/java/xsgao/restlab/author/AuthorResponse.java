package xsgao.restlab.author;

/**
 * Response representation of an author.
 *
 * <p>Serialized directly to JSON; internal state stays on the domain model.
 */
public record AuthorResponse(
        Long id,
        String name) {

    public static AuthorResponse from(Author author) {
        return new AuthorResponse(author.getId(), author.getName());
    }
}
