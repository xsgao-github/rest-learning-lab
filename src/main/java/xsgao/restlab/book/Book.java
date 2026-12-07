package xsgao.restlab.book;

import java.util.Objects;

/**
 * Domain model for a book in the library catalogue.
 *
 * <p>Kept deliberately simple: an in-memory model now, so the lab can focus on
 * HTTP/REST semantics (methods, status codes, headers) before storage concerns.
 */
public class Book {

    private final Long id;
    private String isbn;
    private String title;
    private String author;
    private int publishedYear;
    private boolean available;

    public Book(Long id, String isbn, String title, String author, int publishedYear, boolean available) {
        this.id = id;
        this.isbn = Objects.requireNonNull(isbn, "isbn");
        this.title = Objects.requireNonNull(title, "title");
        this.author = Objects.requireNonNull(author, "author");
        this.publishedYear = publishedYear;
        this.available = available;
    }

    /** Applies a full replacement (used by PUT). */
    public void update(BookRequest request) {
        this.isbn = request.isbn();
        this.title = request.title();
        this.author = request.author();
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

    public String getAuthor() {
        return author;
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
