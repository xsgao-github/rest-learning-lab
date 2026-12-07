package xsgao.restlab.book;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import xsgao.restlab.web.DuplicateIsbnException;
import xsgao.restlab.web.ResourceNotFoundException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookServiceTest {

    private InMemoryBookRepository repository;
    private BookService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryBookRepository();
        service = new BookService(repository);
    }

    private BookRequest request(String isbn, String title) {
        return new BookRequest(isbn, title, "Author", 2020);
    }

    @Test
    void createAssignsIdAndMarksAvailable() {
        BookResponse created = service.create(request("111", "First"));

        assertThat(created.id()).isNotNull();
        assertThat(created.isbn()).isEqualTo("111");
        assertThat(created.available()).isTrue();
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void createRejectsDuplicateIsbn() {
        service.create(request("111", "First"));

        assertThatThrownBy(() -> service.create(request("111", "Second")))
                .isInstanceOf(DuplicateIsbnException.class);
    }

    @Test
    void getMissingThrowsNotFound() {
        assertThatThrownBy(() -> service.get(42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void replaceUpdatesAllFields() {
        BookResponse created = service.create(request("111", "First"));

        BookResponse updated = service.replace(created.id(),
                new BookRequest("111", "Updated", "New Author", 2021));

        assertThat(updated.title()).isEqualTo("Updated");
        assertThat(updated.author()).isEqualTo("New Author");
        assertThat(updated.publishedYear()).isEqualTo(2021);
    }

    @Test
    void replaceMissingThrowsNotFound() {
        assertThatThrownBy(() -> service.replace(42L, request("111", "First")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void replaceRejectsIsbnOwnedByAnotherBook() {
        service.create(request("111", "First"));
        BookResponse second = service.create(request("222", "Second"));

        assertThatThrownBy(() -> service.replace(second.id(), request("111", "Second")))
                .isInstanceOf(DuplicateIsbnException.class);
    }

    @Test
    void deleteRemovesBook() {
        BookResponse created = service.create(request("111", "First"));

        service.delete(created.id());

        assertThat(repository.count()).isZero();
        assertThatThrownBy(() -> service.get(created.id()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteMissingThrowsNotFound() {
        assertThatThrownBy(() -> service.delete(42L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
