package xsgao.restlab.author;

import java.util.Objects;

/**
 * Domain model for an author in the library catalogue.
 *
 * <p>Authors are first-class resources with their own URIs. Books reference an
 * author by id; the response exposes a link rather than embedding a copy.
 */
public class Author {

    private final Long id;
    private String name;

    public Author(Long id, String name) {
        this.id = id;
        this.name = Objects.requireNonNull(name, "name");
    }

    /** Applies a full replacement (used by PUT). */
    public void update(AuthorRequest request) {
        this.name = request.name();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
