package xsgao.restlab.author;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import xsgao.restlab.book.Book;
import xsgao.restlab.book.BookResponse;
import xsgao.restlab.book.InMemoryBookRepository;
import xsgao.restlab.web.AuthorHasBooksException;
import xsgao.restlab.web.ResourceNotFoundException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuthorServiceTest {

    private InMemoryAuthorRepository authorRepository;
    private InMemoryBookRepository bookRepository;
    private AuthorService service;

    @BeforeEach
    void setUp() {
        authorRepository = new InMemoryAuthorRepository();
        bookRepository = new InMemoryBookRepository();
        service = new AuthorService(authorRepository, bookRepository);
    }

    @Test
    void createAssignsId() {
        AuthorResponse created = service.create(new AuthorRequest("Joshua Bloch"));

        assertThat(created.id()).isNotNull();
        assertThat(created.name()).isEqualTo("Joshua Bloch");
        assertThat(authorRepository.count()).isEqualTo(1);
    }

    @Test
    void getMissingThrowsNotFound() {
        assertThatThrownBy(() -> service.get(42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void replaceUpdatesName() {
        AuthorResponse created = service.create(new AuthorRequest("J. Bloch"));

        AuthorResponse updated = service.replace(created.id(), new AuthorRequest("Joshua Bloch"));

        assertThat(updated.name()).isEqualTo("Joshua Bloch");
    }

    @Test
    void replaceMissingThrowsNotFound() {
        assertThatThrownBy(() -> service.replace(42L, new AuthorRequest("Nobody")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteRemovesAuthor() {
        AuthorResponse created = service.create(new AuthorRequest("Joshua Bloch"));

        service.delete(created.id());

        assertThat(authorRepository.count()).isZero();
        assertThatThrownBy(() -> service.get(created.id()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteMissingThrowsNotFound() {
        assertThatThrownBy(() -> service.delete(42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteWithBooksThrowsConflict() {
        AuthorResponse created = service.create(new AuthorRequest("Joshua Bloch"));
        bookRepository.save(new Book(null, "111", "Effective Java", created.id(), 2018, true));

        assertThatThrownBy(() -> service.delete(created.id()))
                .isInstanceOf(AuthorHasBooksException.class);
        assertThat(authorRepository.count()).isEqualTo(1);
    }

    @Test
    void listBooksReturnsOnlyThatAuthorsBooks() {
        AuthorResponse bloch = service.create(new AuthorRequest("Joshua Bloch"));
        AuthorResponse martin = service.create(new AuthorRequest("Robert C. Martin"));
        bookRepository.save(new Book(null, "111", "Effective Java", bloch.id(), 2018, true));
        bookRepository.save(new Book(null, "222", "Clean Code", martin.id(), 2008, true));

        List<BookResponse> books = service.listBooks(bloch.id());

        assertThat(books).extracting(BookResponse::title)
                .containsExactly("Effective Java");
    }

    @Test
    void listBooksForMissingAuthorThrowsNotFound() {
        assertThatThrownBy(() -> service.listBooks(42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
