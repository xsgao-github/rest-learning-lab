package xsgao.restlab.author;

import org.springframework.stereotype.Service;
import xsgao.restlab.book.BookRepository;
import xsgao.restlab.book.BookResponse;
import xsgao.restlab.web.AuthorHasBooksException;
import xsgao.restlab.web.ResourceNotFoundException;

import java.util.List;

@Service
public class AuthorService {

    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;

    public AuthorService(AuthorRepository authorRepository, BookRepository bookRepository) {
        this.authorRepository = authorRepository;
        this.bookRepository = bookRepository;
    }

    public List<AuthorResponse> list() {
        return authorRepository.findAll().stream()
                .map(AuthorResponse::from)
                .toList();
    }

    public AuthorResponse get(Long id) {
        return authorRepository.findById(id)
                .map(AuthorResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Author " + id + " was not found"));
    }

    public AuthorResponse create(AuthorRequest request) {
        return AuthorResponse.from(authorRepository.save(new Author(null, request.name())));
    }

    public AuthorResponse replace(Long id, AuthorRequest request) {
        Author author = authorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Author " + id + " was not found"));
        author.update(request);
        return AuthorResponse.from(authorRepository.save(author));
    }

    /**
     * Removes an author. Referential integrity is enforced here rather than in
     * the repository: deleting an author that still owns books is a conflict
     * ({@code 409}), not a silent cascade.
     */
    public void delete(Long id) {
        if (!authorRepository.existsById(id)) {
            throw new ResourceNotFoundException("Author " + id + " was not found");
        }
        if (bookRepository.existsByAuthorId(id)) {
            throw new AuthorHasBooksException("Author " + id + " still has books");
        }
        authorRepository.deleteById(id);
    }

    /**
     * A filtered view of the book collection. The books remain addressable at
     * {@code /api/books/{id}}; this URI expresses "books by this author", not
     * containment.
     */
    public List<BookResponse> listBooks(Long id) {
        if (!authorRepository.existsById(id)) {
            throw new ResourceNotFoundException("Author " + id + " was not found");
        }
        return bookRepository.findByAuthorId(id).stream()
                .map(BookResponse::from)
                .toList();
    }
}
