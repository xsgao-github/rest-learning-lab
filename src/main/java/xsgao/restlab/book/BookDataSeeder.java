package xsgao.restlab.book;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds a few books on first start so the API is explorable immediately.
 *
 * <p>Uses the repository directly (not the service) to stay independent of the
 * ISBN uniqueness rules while bootstrapping.
 */
@Component
public class BookDataSeeder implements ApplicationRunner {

    private final BookRepository repository;

    public BookDataSeeder(BookRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }
        repository.save(new Book(null, "978-0134685991", "Effective Java", "Joshua Bloch", 2018, true));
        repository.save(new Book(null, "978-0321356680", "Effective Java (2nd Edition)", "Joshua Bloch", 2008, true));
        repository.save(new Book(null, "978-0132350884", "Clean Code", "Robert C. Martin", 2008, true));
        repository.save(new Book(null, "978-0201633610", "Design Patterns", "Erich Gamma et al.", 1994, true));
    }
}
