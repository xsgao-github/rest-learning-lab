package xsgao.restlab.book;

import java.util.List;
import java.util.Optional;

/**
 * Storage abstraction for books.
 *
 * <p>The baseline uses an in-memory implementation. Later modules can swap in a
 * database repository without changing the controller or service contract.
 */
public interface BookRepository {

    List<Book> findAll();

    Optional<Book> findById(Long id);

    Optional<Book> findByIsbn(String isbn);

    Book save(Book book);

    boolean deleteById(Long id);

    long count();
}
