# Build from Scratch

The file-by-file order used to build this baseline by hand. Each phase ends
with a checkpoint; do not move on until it passes.

The finished code lives in `src/`; this guide explains **why each file exists
and what to verify after creating it**, not just what to type.

> This guide reconstructs the **Module 0 baseline**. Later modules modify these
> files in place; apply them in order from [roadmap.md](roadmap.md), using each
> module's guide for the increment.

> **Identifiers:** set `groupId` to your own (this repo uses `xsgao.lab`). The
> Java package throughout is `xsgao.restlab`, matching the sources. Maven's
> `groupId` and the Java package are independent.

---

## Phase 0 — Prerequisites

- JDK 25: `java -version`
- Maven 3.9+: `mvn -v`
- Empty directory, `git init`

## Phase 1 — Build skeleton

Nothing compiles until the POM exists. Create `pom.xml` first.

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.5.16</version>
    <relativePath/>
</parent>

<groupId>xsgao.lab</groupId>
<artifactId>rest-learning-lab</artifactId>
<version>1.0-SNAPSHOT</version>

<properties>
    <java.version>25</java.version>
</properties>
```

Dependencies:

| Starter | Why |
| --- | --- |
| `spring-boot-starter-web` | Controllers, embedded Tomcat, Jackson |
| `spring-boot-starter-validation` | Bean Validation on request records |
| `spring-boot-starter-actuator` | `/actuator/health` for smoke tests and CI |
| `spring-boot-starter-test` (`test`) | JUnit 5, AssertJ, MockMvc, Mockito |

Plugin: `spring-boot-maven-plugin`.

Then the entry point, `src/main/java/xsgao/restlab/RestLabApplication.java`:

```java
@SpringBootApplication
public class RestLabApplication {
    public static void main(String[] args) {
        SpringApplication.run(RestLabApplication.class, args);
    }
}
```

**Checkpoint:** `mvn clean compile` succeeds (proves the parent, Java version,
and dependency resolution are correct).

## Phase 2 — Domain and wire types

Create the three book types before any HTTP code. They establish the
domain/DTO split the rest of the lab depends on.

`book/Book.java` — mutable domain model:

```java
public class Book {
    private final Long id;          // null until saved
    private String isbn;
    private String title;
    private String author;
    private int publishedYear;
    private boolean available;

    // constructor validates non-null isbn/title/author

    /** Applies a full replacement (used by PUT). */
    public void update(BookRequest request) {
        this.isbn = request.isbn();
        this.title = request.title();
        this.author = request.author();
        this.publishedYear = request.publishedYear();
    }

    // getters; setAvailable(boolean)
}
```

`book/BookRequest.java` — validated input representation:

```java
public record BookRequest(
        @NotBlank @Size(max = 20) String isbn,
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 120) String author,
        @NotNull @Min(1000) @Max(2100) Integer publishedYear) {
}
```

`book/BookResponse.java` — output representation:

```java
public record BookResponse(
        Long id, String isbn, String title,
        String author, int publishedYear, boolean available) {

    public static BookResponse from(Book book) {
        return new BookResponse(book.getId(), book.getIsbn(), book.getTitle(),
                book.getAuthor(), book.getPublishedYear(), book.isAvailable());
    }
}
```

Why split: the domain can change without silently changing the JSON contract,
and internal fields cannot leak onto the wire.

**Checkpoint:** `mvn clean compile`.

## Phase 3 — Storage abstraction

Interface first, implementation second.

`book/BookRepository.java`:

```java
List<Book> findAll();
Optional<Book> findById(Long id);
Optional<Book> findByIsbn(String isbn);
Book save(Book book);
boolean deleteById(Long id);
long count();
```

`book/InMemoryBookRepository.java` — `@Repository`, backed by
`ConcurrentHashMap<Long, Book>` and `AtomicLong`. The only non-obvious rule is
in `save`: assign an ID **only** when the incoming book has none.

```java
@Override
public Book save(Book book) {
    if (book.getId() == null) {
        Book persisted = new Book(sequence.incrementAndGet(), book.getIsbn(),
                book.getTitle(), book.getAuthor(), book.getPublishedYear(),
                book.isAvailable());
        books.put(persisted.getId(), persisted);
        return persisted;
    }
    books.put(book.getId(), book);
    return book;
}
```

`findAll()` sorts by ID so responses are deterministic across runs.

**Checkpoint:** `mvn clean compile`.

## Phase 4 — Service (business rules)

`book/BookService.java`, `@Service`, constructor-injected repository.

- `list()` / `get(id)` map to `BookResponse`; missing id throws
  `ResourceNotFoundException`.
- `create(request)` checks ISBN uniqueness, builds a `Book`, saves.
- `replace(id, request)` loads-or-404s, checks uniqueness **excluding the
  current id**, calls `book.update(...)`, saves.
- `delete(id)` 404s when `deleteById` returns false.
- `ensureIsbnAvailable(isbn, currentId)` throws `DuplicateIsbnException` when
  another book owns the ISBN.

This is the only place that knows the uniqueness rule. The controller never
sees it.

**Checkpoint:** `mvn clean compile` (the exception types arrive in Phase 6;
create them now if you want this to compile).

## Phase 5 — HTTP layer

`book/BookController.java`:

```java
@RestController
@RequestMapping("/api/books")
public class BookController {
    private final BookService bookService;
    // constructor injection
```

| Method | Signature | Response |
| --- | --- | --- |
| `GET /api/books` | `List<BookResponse> list()` | `200` |
| `GET /api/books/{id}` | `BookResponse get(@PathVariable Long id)` | `200`, `404` |
| `POST /api/books` | `ResponseEntity<BookResponse> create(@Valid @RequestBody BookRequest)` | `201` + `Location` |
| `PUT /api/books/{id}` | `BookResponse replace(...)` | `200` |
| `DELETE /api/books/{id}` | `@ResponseStatus(NO_CONTENT) void delete(...)` | `204` |

The create method is where the `201` + `Location` convention lives:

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

**Checkpoint:** `mvn spring-boot:run`, then `curl -i localhost:8080/api/books`.
You get `200` with an empty list (seeding is Phase 7). The app context starting
is the real signal here.

## Phase 6 — Error contract

Create the exception types:

- `web/ResourceNotFoundException` → `404`
- `web/DuplicateIsbnException` → `409`

Then `web/ApiExceptionHandler`:

```java
@Order(Ordered.HIGHEST_PRECEDENCE)   // beat Boot's built-in ProblemDetails handler
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail handleNotFound(ResourceNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Resource not found");
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException exception) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, detail);
        problem.setTitle("Validation failed");
        return problem;
    }
    // plus DuplicateIsbnException -> 409
}
```

Returning `ProblemDetail` makes Spring emit `Content-Type:
application/problem+json` with `type`, `title`, `status`, `detail`.

**Checkpoint:** `curl -i localhost:8080/api/books/9999` → `404` and
`application/problem+json`.

## Phase 7 — Seed data and configuration

`book/BookDataSeeder.java` — `@Component implements ApplicationRunner`:

```java
if (repository.count() > 0) {
    return;
}
repository.save(new Book(null, "978-0134685991", "Effective Java", "Joshua Bloch", 2018, true));
// ... three more
```

It writes through the repository, not the service, so seeding is not subject to
the ISBN uniqueness rule.

`src/main/resources/application.yml`:

```yaml
spring:
  application:
    name: rest-learning-lab
  mvc:
    problemdetails:
      enabled: true      # problem+json for framework errors too, not just ours
server:
  port: 8080
management:
  endpoints:
    web:
      exposure:
        include: health,info
```

**Checkpoint:** restart and `curl -i localhost:8080/api/books` → four books.

## Phase 8 — Tests

Three layers, three kinds of test:

| Test | Slice | Proves |
| --- | --- | --- |
| `RestLabApplicationTests` | `@SpringBootTest` | The full context wires (controllers, service, repository, seeder) |
| `BookServiceTest` | Plain JUnit + real in-memory repo | Uniqueness, 404s, replacement rules — no Spring |
| `BookControllerTest` | `@WebMvcTest` + `@MockBean BookService` | Status codes, `Location`, JSON shape, problem+json |

Controller test shape:

```java
@WebMvcTest(BookController.class)
class BookControllerTest {
    @Autowired MockMvc mockMvc;
    @MockBean BookService bookService;

    @Test
    void createReturns201WithLocationHeader() throws Exception {
        when(bookService.create(any(BookRequest.class))).thenReturn(EFFECTIVE_JAVA);

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isbn":"978-0134685991","title":"Effective Java",
                                 "author":"Joshua Bloch","publishedYear":2018}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/books/1")));
    }
}
```

**Checkpoint:** `mvn test` — all green.

## Phase 9 — Operator tooling

`scripts/smoke-test.ps1` exercises the running server end to end: health →
list → create (random ISBN) → get → put → expect 404 → delete. It asserts the
`404` via the exception response's status code, and prints each status.

**Checkpoint:** server running, `.\scripts\smoke-test.ps1` prints all green.

## Phase 10 — CI and hygiene

`.github/workflows/ci.yml`:

```yaml
steps:
  - uses: actions/checkout@v5
  - uses: actions/setup-java@v5
    with:
      java-version: '25'
      distribution: 'temurin'
      cache: maven
  - run: mvn -B verify
```

`.gitignore` — at minimum `target/`, IDE directories, `.env`, and
`.claude/settings.local.json`.

**Checkpoint:** push; the workflow is green on `main`.

## Phase 11 — Documentation

- `README.md` — quick start, curl examples, project structure.
- `docs/module-00-setup.md` — the concepts and wire behaviour for Module 0.
- `docs/roadmap.md` + `PLAN.md` — Modules 1–14 as prompts.
- This file — the construction order.

---

## The rules that make it hang together

1. **Dependencies point inward:** controller → service → repository interface.
   The domain model knows nothing about HTTP.
2. **Three types per resource:** domain (`Book`), input (`BookRequest`), output
   (`BookResponse`). Validation lives on the input; serialization on the output.
3. **HTTP semantics live in the controller:** methods, status codes, `Location`,
   `204`. Business rules live in the service. Storage lives behind the
   repository interface.
4. **Errors are a contract:** every client error is RFC 7807
   `application/problem+json`, so clients parse one shape.
5. **Later modules change wire behaviour, not architecture.** Keep
   `/api/books` stable so responses stay comparable module to module.
