# Module 1: Resource Modeling & URI Design

## Topic

Turning a field (`Book.author`) into a first-class resource (`Author`) with its
own URIs, and referencing it by identity instead of embedding a copy.

## Key REST / HTTP Concepts

- **Resources are nouns with stable URIs**: `/api/authors` is a collection,
  `/api/authors/{id}` is one member. The HTTP method carries the verb.
- **Reference by identity, not by value**: a book carries `authorId` and an
  `authorUrl` link. The author's name is not copied into the book
  representation, so it cannot drift out of sync.
- **Nested URIs are for navigation, not ownership**:
  `/api/authors/{id}/books` is a filtered view of the book collection. Every
  book is still addressable at `/api/books/{id}`. If the book had no canonical
  URI of its own, nesting would be containment.
- **Referential integrity is an HTTP concern**: deleting an author that still
  has books returns `409 Conflict`, not `204` and not a silent cascade.
- **Relative links are real links**: `authorUrl` is a relative reference
  (RFC 8288), resolved against the request URI. Module 8 upgrades it to an
  absolute HATEOAS link.

## What Changed

- `Book.author` (`String`) became `Book.authorId` (`Long`).
- `BookRequest` now takes `authorId` instead of `author`.
- `BookResponse` exposes `authorId` and `authorUrl`; the embedded name is gone.
- New `author` package: domain, request/response, repository, service, controller.
- New errors: `400` for an unknown `authorId`, `409` when deleting an author
  that still owns books.

The `/api/books` endpoints keep their paths and methods; only the author field
in the body changed shape.

## Template Code

### Reference the author as a link

```java
public record BookResponse(
        Long id, String isbn, String title,
        Long authorId, String authorUrl,
        int publishedYear, boolean available) {

    public static BookResponse from(Book book) {
        return new BookResponse(book.getId(), book.getIsbn(), book.getTitle(),
                book.getAuthorId(), "/api/authors/" + book.getAuthorId(),
                book.getPublishedYear(), book.isAvailable());
    }
}
```

### Nested collection view

```java
@GetMapping("/{id}/books")
public List<BookResponse> books(@PathVariable Long id) {
    return authorService.listBooks(id);
}
```

### Delete with referential integrity

```java
public void delete(Long id) {
    if (!authorRepository.existsById(id)) {
        throw new ResourceNotFoundException("Author " + id + " was not found");
    }
    if (bookRepository.existsByAuthorId(id)) {
        throw new AuthorHasBooksException("Author " + id + " still has books");
    }
    authorRepository.deleteById(id);
}
```

## Endpoints

| Method | Path | Success | Notes |
| --- | --- | --- | --- |
| `GET` | `/api/authors` | `200` | Returns the collection |
| `GET` | `/api/authors/{id}` | `200` | `404` when missing |
| `POST` | `/api/authors` | `201` | `Location` header; `400` invalid |
| `PUT` | `/api/authors/{id}` | `200` | Full replacement; `404` when missing |
| `DELETE` | `/api/authors/{id}` | `204` | `404` missing; `409` still has books |
| `GET` | `/api/authors/{id}/books` | `200` | Filtered view; `404` missing author |

`GET/POST/PUT/DELETE /api/books` are unchanged except that the body carries
`authorId` rather than `author`.

## Verification

```bash
mvn clean verify
mvn spring-boot:run
```

With the server running:

```bash
# Authors are seeded, so the collection is not empty
curl -i http://localhost:8080/api/authors

# Only this author's books; the books are still at /api/books/{id}
curl -i http://localhost:8080/api/authors/1/books

# Create a book for an existing author -> 201 + Location
curl -i -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"isbn":"978-0134757599","title":"Refactoring","authorId":4,"publishedYear":2018}'

# Unknown author -> 400 application/problem+json
curl -i -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"isbn":"978-0000000000","title":"Orphan","authorId":9999,"publishedYear":2018}'

# Deleting an author that still has books -> 409
curl -i -X DELETE http://localhost:8080/api/authors/1
```

Expected: `/api/authors` lists four seeded authors, the nested collection
returns only that author's books, an unknown `authorId` yields `400` with title
`Unknown author`, and deleting a referenced author yields `409` with title
`Author has books`.
