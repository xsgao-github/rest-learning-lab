package xsgao.restlab.author;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import xsgao.restlab.book.BookResponse;

import java.net.URI;
import java.util.List;

/**
 * Author resource: a first-class noun with its own collection and members.
 *
 * <p>URI design demonstrated here:
 * <ul>
 *   <li>{@code /api/authors} is the collection; {@code /api/authors/{id}} is one member.</li>
 *   <li>{@code /api/authors/{id}/books} is a <em>filtered view</em> of books,
 *       not containment — each book is still addressable at {@code /api/books/{id}}.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/authors")
public class AuthorController {

    private final AuthorService authorService;

    public AuthorController(AuthorService authorService) {
        this.authorService = authorService;
    }

    @GetMapping
    public List<AuthorResponse> list() {
        return authorService.list();
    }

    @GetMapping("/{id}")
    public AuthorResponse get(@PathVariable Long id) {
        return authorService.get(id);
    }

    @PostMapping
    public ResponseEntity<AuthorResponse> create(@Valid @RequestBody AuthorRequest request) {
        AuthorResponse created = authorService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public AuthorResponse replace(@PathVariable Long id, @Valid @RequestBody AuthorRequest request) {
        return authorService.replace(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        authorService.delete(id);
    }

    @GetMapping("/{id}/books")
    public List<BookResponse> books(@PathVariable Long id) {
        return authorService.listBooks(id);
    }
}
