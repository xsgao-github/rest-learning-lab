package xsgao.restlab.book;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import xsgao.restlab.author.Author;
import xsgao.restlab.author.AuthorRepository;

/**
 * Seeds a few authors and books on first start so the API is explorable
 * immediately.
 *
 * <p>Uses the repositories directly (not the services) to stay independent of
 * the ISBN uniqueness and author-reference rules while bootstrapping. Authors
 * are seeded first so books can reference their generated ids.
 */
@Component
public class BookDataSeeder implements ApplicationRunner {

    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;

    public BookDataSeeder(AuthorRepository authorRepository, BookRepository bookRepository) {
        this.authorRepository = authorRepository;
        this.bookRepository = bookRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (authorRepository.count() > 0 || bookRepository.count() > 0) {
            return;
        }

        Author bloch = authorRepository.save(new Author(null, "Joshua Bloch"));
        Author martin = authorRepository.save(new Author(null, "Robert C. Martin"));
        Author gamma = authorRepository.save(new Author(null, "Erich Gamma"));
        authorRepository.save(new Author(null, "Martin Fowler"));

        bookRepository.save(new Book(null, "978-0134685991", "Effective Java", bloch.getId(), 2018, true));
        bookRepository.save(new Book(null, "978-0321356680", "Effective Java (2nd Edition)", bloch.getId(), 2008, true));
        bookRepository.save(new Book(null, "978-0132350884", "Clean Code", martin.getId(), 2008, true));
        bookRepository.save(new Book(null, "978-0201633610", "Design Patterns", gamma.getId(), 1994, true));
    }
}
