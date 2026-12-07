# Module 0: Getting Started — Baseline CRUD & HTTP Semantics

## Topic

A working resource with the five core operations, and the HTTP semantics attached to each.

## Key REST / HTTP Concepts

- **Resource-oriented URIs**: `/api/books` is a collection; `/api/books/{id}` is one member. No verbs in the path.
- **Method semantics**: `GET` is safe and idempotent, `PUT` is idempotent replacement, `DELETE` is idempotent removal, `POST` creates a new member.
- **Status codes carry meaning**: `200 OK` read/update, `201 Created` create, `204 No Content` delete, `404 Not Found` missing member, `400 Bad Request` invalid body, `409 Conflict` duplicate unique value.
- **`Location` header**: a `201` response tells the client where the new resource lives.
- **Representations**: `BookRequest` (input) and `BookResponse` (output) are distinct from the `Book` domain model.

## Template Code

### Create with `201` and `Location`

```java
@PostMapping
public ResponseEntity<BookResponse> create(@Valid @RequestBody BookRequest request) {
    BookResponse created = bookService.create(request);
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.id())
            .toUri();
    return ResponseEntity.created(location).body(created);
}
```

### Delete with `204`

```java
@DeleteMapping("/{id}")
@ResponseStatus(HttpStatus.NO_CONTENT)
public void delete(@PathVariable Long id) {
    bookService.delete(id);
}
```

### Errors as RFC 7807 `ProblemDetail`

```java
@ExceptionHandler(ResourceNotFoundException.class)
ProblemDetail handleNotFound(ResourceNotFoundException exception) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.NOT_FOUND, exception.getMessage());
    problem.setTitle("Resource not found");
    return problem;
}
```

## Endpoints

| Method | Path | Success | Notes |
| --- | --- | --- | --- |
| `GET` | `/api/books` | `200` | Returns the collection |
| `GET` | `/api/books/{id}` | `200` | `404` when missing |
| `POST` | `/api/books` | `201` | `Location` header; `400` invalid, `409` duplicate ISBN |
| `PUT` | `/api/books/{id}` | `200` | Full replacement; `404` when missing |
| `DELETE` | `/api/books/{id}` | `204` | `404` when missing |

## Verification

```bash
mvn clean verify
mvn spring-boot:run
```

With the server running:

```bash
curl -i http://localhost:8080/api/books
curl -i http://localhost:8080/api/books/9999
curl -i -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"isbn":"978-0134757599","title":"Refactoring","author":"Martin Fowler","publishedYear":2018}'
```

Expected: the list returns four seeded books, the missing id returns a `404` `application/problem+json` body, and the create returns `201` with a `Location` header pointing at the new member.
