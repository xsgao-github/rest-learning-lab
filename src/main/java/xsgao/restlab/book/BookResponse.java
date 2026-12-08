package xsgao.restlab.book;

/**
 * Response representation of a book.
 *
 * <p>Serialized directly to JSON. Keeping the response type separate from the
 * domain model prevents internal fields from leaking onto the wire.
 *
 * <p>The author is exposed as {@code authorId} plus {@code authorUrl} rather
 * than an embedded name. The URL is a relative reference (RFC 8288), resolved
 * against the request URI; Module 8 upgrades it to an absolute HATEOAS link.
 */
public record BookResponse(
        Long id,
        String isbn,
        String title,
        Long authorId,
        String authorUrl,
        int publishedYear,
        boolean available) {

    public static BookResponse from(Book book) {
        return new BookResponse(
                book.getId(),
                book.getIsbn(),
                book.getTitle(),
                book.getAuthorId(),
                "/api/authors/" + book.getAuthorId(),
                book.getPublishedYear(),
                book.isAvailable());
    }
}
