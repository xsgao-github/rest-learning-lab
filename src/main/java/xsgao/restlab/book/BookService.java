package xsgao.restlab.book;

import org.springframework.stereotype.Service;
import xsgao.restlab.author.AuthorRepository;
import xsgao.restlab.web.DuplicateIsbnException;
import xsgao.restlab.web.ResourceNotFoundException;
import xsgao.restlab.web.UnknownAuthorException;

import java.util.List;

@Service
public class BookService {

    private final BookRepository repository;
    private final AuthorRepository authorRepository;

    public BookService(BookRepository repository, AuthorRepository authorRepository) {
        this.repository = repository;
        this.authorRepository = authorRepository;
    }

    public List<BookResponse> list() {
        return repository.findAll().stream()
                .map(BookResponse::from)
                .toList();
    }

    public BookResponse get(Long id) {
        return repository.findById(id)
                .map(BookResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Book " + id + " was not found"));
    }

    public BookResponse create(BookRequest request) {
        ensureIsbnAvailable(request.isbn(), null);
        ensureAuthorExists(request.authorId());
        Book book = new Book(null, request.isbn(), request.title(), request.authorId(),
                request.publishedYear(), true);
        return BookResponse.from(repository.save(book));
    }

    public BookResponse replace(Long id, BookRequest request) {
        Book book = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Book " + id + " was not found"));
        ensureIsbnAvailable(request.isbn(), id);
        ensureAuthorExists(request.authorId());
        book.update(request);
        return BookResponse.from(repository.save(book));
    }

    public void delete(Long id) {
        if (!repository.deleteById(id)) {
            throw new ResourceNotFoundException("Book " + id + " was not found");
        }
    }

    private void ensureIsbnAvailable(String isbn, Long currentId) {
        repository.findByIsbn(isbn).ifPresent(existing -> {
            if (!existing.getId().equals(currentId)) {
                throw new DuplicateIsbnException("A book with ISBN " + isbn + " already exists");
            }
        });
    }

    private void ensureAuthorExists(Long authorId) {
        if (!authorRepository.existsById(authorId)) {
            throw new UnknownAuthorException("Author " + authorId + " was not found");
        }
    }
}
