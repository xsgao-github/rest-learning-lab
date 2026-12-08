package xsgao.restlab.author;

import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe, in-memory author store.
 *
 * <p>State is lost on restart by design; the lab focuses on HTTP behaviour.
 */
@Repository
public class InMemoryAuthorRepository implements AuthorRepository {

    private final ConcurrentHashMap<Long, Author> authors = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public List<Author> findAll() {
        return authors.values().stream()
                .sorted((a, b) -> Long.compare(a.getId(), b.getId()))
                .toList();
    }

    @Override
    public Optional<Author> findById(Long id) {
        return Optional.ofNullable(authors.get(id));
    }

    @Override
    public boolean existsById(Long id) {
        return authors.containsKey(id);
    }

    @Override
    public Author save(Author author) {
        if (author.getId() == null) {
            Author persisted = new Author(sequence.incrementAndGet(), author.getName());
            authors.put(persisted.getId(), persisted);
            return persisted;
        }
        authors.put(author.getId(), author);
        return author;
    }

    @Override
    public boolean deleteById(Long id) {
        return authors.remove(id) != null;
    }

    @Override
    public long count() {
        return authors.size();
    }
}
