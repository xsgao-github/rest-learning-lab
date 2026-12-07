package xsgao.restlab.book;

/**
 * Response representation of a book.
 *
 * <p>Serialized directly to JSON. Keeping the response type separate from the
 * domain model prevents internal fields from leaking onto the wire.
 */
public record BookResponse(
        Long id,
        String isbn,
        String title,
        String author,
        int publishedYear,
        boolean available) {

    public static BookResponse from(Book book) {
        return new BookResponse(
                book.getId(),
                book.getIsbn(),
                book.getTitle(),
                book.getAuthor(),
                book.getPublishedYear(),
                book.isAvailable());
    }
}
