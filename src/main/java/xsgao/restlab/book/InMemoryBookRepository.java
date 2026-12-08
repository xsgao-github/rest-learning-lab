package xsgao.restlab.book;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe, in-memory book store for the baseline module.
 *
 * <p>State is lost on restart by design; the point is to exercise HTTP
 * behaviour, not persistence.
 */
@Repository
public class InMemoryBookRepository implements BookRepository {

    private final ConcurrentHashMap<Long, Book> books = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public List<Book> findAll() {
        return books.values().stream()
                .sorted((a, b) -> Long.compare(a.getId(), b.getId()))
                .toList();
    }

    @Override
    public Optional<Book> findById(Long id) {
        return Optional.ofNullable(books.get(id));
    }

    @Override
    public Optional<Book> findByIsbn(String isbn) {
        return books.values().stream()
                .filter(book -> book.getIsbn().equals(isbn))
                .findFirst();
    }

    @Override
    public List<Book> findByAuthorId(Long authorId) {
        return books.values().stream()
                .filter(book -> book.getAuthorId().equals(authorId))
                .sorted((a, b) -> Long.compare(a.getId(), b.getId()))
                .toList();
    }

    @Override
    public boolean existsByAuthorId(Long authorId) {
        return books.values().stream()
                .anyMatch(book -> book.getAuthorId().equals(authorId));
    }

    @Override
    public Book save(Book book) {
        if (book.getId() == null) {
            Book persisted = new Book(
                    sequence.incrementAndGet(),
                    book.getIsbn(),
                    book.getTitle(),
                    book.getAuthorId(),
                    book.getPublishedYear(),
                    book.isAvailable());
            books.put(persisted.getId(), persisted);
            return persisted;
        }
        books.put(book.getId(), book);
        return book;
    }

    @Override
    public boolean deleteById(Long id) {
        return books.remove(id) != null;
    }

    @Override
    public long count() {
        return books.size();
    }
}
