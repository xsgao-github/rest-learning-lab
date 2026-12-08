package xsgao.restlab.author;

import java.util.List;
import java.util.Optional;

/**
 * Storage abstraction for authors.
 *
 * <p>Mirrors {@code BookRepository}: the in-memory implementation can be
 * replaced without changing the service or controller contract.
 */
public interface AuthorRepository {

    List<Author> findAll();

    Optional<Author> findById(Long id);

    boolean existsById(Long id);

    Author save(Author author);

    boolean deleteById(Long id);

    long count();
}
