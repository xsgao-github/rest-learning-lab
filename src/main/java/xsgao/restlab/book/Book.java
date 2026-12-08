package xsgao.restlab.book;

import java.util.Objects;

/**
 * Domain model for a book in the library catalogue.
 *
 * <p>Kept deliberately simple: an in-memory model now, so the lab can focus on
 * HTTP/REST semantics (methods, status codes, headers) before storage concerns.
 *
 * <p>{@code authorId} is a foreign key into the author resource. The book does
 * not embed the author's data; responses expose a link instead.
 */
public class Book {

    private final Long id;
    private String isbn;
    private String title;
    private Long authorId;
    private int publishedYear;
    private boolean available;

    public Book(Long id, String isbn, String title, Long authorId, int publishedYear, boolean available) {
        this.id = id;
        this.isbn = Objects.requireNonNull(isbn, "isbn");
        this.title = Objects.requireNonNull(title, "title");
        this.authorId = Objects.requireNonNull(authorId, "authorId");
        this.publishedYear = publishedYear;
        this.available = available;
    }

    /** Applies a full replacement (used by PUT). */
    public void update(BookRequest request) {
        this.isbn = request.isbn();
        this.title = request.title();
        this.authorId = request.authorId();
        this.publishedYear = request.publishedYear();
    }

    public Long getId() {
        return id;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public int getPublishedYear() {
        return publishedYear;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
