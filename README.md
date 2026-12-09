# REST Learning Lab

A hands-on, modular Java lab for learning **REST and HTTP API design** by building a small library API with Spring Boot. Each module introduces one REST concept, implements it against the running API, and documents the wire-level behaviour you can observe with `curl`.

The goal is to understand REST as it actually exists on the wire — methods, status codes, headers, representations, caching, conditional requests, concurrency, and hypermedia — rather than treating "REST" as a synonym for "JSON over HTTP".

## 🛠️ Tech Stack

- **Language & Build:** Java 17, Maven
- **Framework:** Spring Boot 3.3 (Spring Web MVC, Bean Validation, Actuator)
- **Testing:** JUnit 5, MockMvc, AssertJ
- **CI:** GitHub Actions

## 🚀 Quick Start

### Prerequisites

- [Java 17+](https://adoptium.net/)
- [Maven 3.9+](https://maven.apache.org/download.cgi)

### Run

```bash
mvn spring-boot:run
```

The API starts on `http://localhost:8080`:

- Books: `http://localhost:8080/api/books`
- Authors: `http://localhost:8080/api/authors`
- Health: `http://localhost:8080/actuator/health`

### Build & Test

```bash
mvn clean verify
```

### Rebuilding from Scratch

To reconstruct this baseline file-by-file, follow [docs/build-from-scratch.md](docs/build-from-scratch.md).

### Try It

```bash
# List the seeded books and authors
curl -i http://localhost:8080/api/books
curl -i http://localhost:8080/api/authors

# Create an author -> 201 Created + Location header
curl -i -X POST http://localhost:8080/api/authors \
  -H "Content-Type: application/json" \
  -d '{"name":"Martin Fowler"}'

# Create a book for that author (use the id returned above) -> 201 + Location
curl -i -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"isbn":"978-0134757599","title":"Refactoring","authorId":5,"publishedYear":2018}'

# One author's books: a filtered view, not containment
curl -i http://localhost:8080/api/authors/5/books

# Replace the book (use the id returned above) -> 200 OK
curl -i -X PUT http://localhost:8080/api/books/5 \
  -H "Content-Type: application/json" \
  -d '{"isbn":"978-0134757599","title":"Refactoring (2nd)","authorId":5,"publishedYear":2018}'

# Fetch a missing id -> 404 + application/problem+json
curl -i http://localhost:8080/api/books/9999

# Delete it -> 204 No Content
curl -i -X DELETE http://localhost:8080/api/books/5
```

A PowerShell smoke test that exercises the whole baseline is included:

```powershell
.\scripts\smoke-test.ps1
```

## 📂 Project Structure

```text
src/main/java/xsgao/restlab/
├── RestLabApplication.java       # Spring Boot entry point
├── author/
│   ├── Author.java               # Domain model
│   ├── AuthorRequest.java        # Validated request body (create/replace)
│   ├── AuthorResponse.java       # Response representation
│   ├── AuthorRepository.java     # Storage abstraction
│   ├── InMemoryAuthorRepository.java
│   ├── AuthorService.java        # Use cases + referential integrity
│   └── AuthorController.java     # Author resource + nested book view
├── book/
│   ├── Book.java                 # Domain model (authorId foreign key)
│   ├── BookRequest.java          # Validated request body (create/replace)
│   ├── BookResponse.java         # Response representation (author link)
│   ├── BookRepository.java       # Storage abstraction
│   ├── InMemoryBookRepository.java
│   ├── BookService.java          # Use cases + uniqueness/author rules
│   ├── BookController.java       # HTTP verbs, status codes, Location header
│   └── BookDataSeeder.java       # Seeds authors and books on first start
└── web/
    ├── ApiExceptionHandler.java  # RFC 7807 ProblemDetail mapping
    ├── ResourceNotFoundException.java
    ├── DuplicateIsbnException.java
    ├── UnknownAuthorException.java
    └── AuthorHasBooksException.java
```

## 🗺️ Learning Roadmap

This project is organized as a series of modules. **Module 0** is the working baseline; later modules each add one HTTP/REST capability and document the observed wire behaviour. See [docs/roadmap.md](docs/roadmap.md) for the detailed plan and [PLAN.md](PLAN.md) for copy-paste prompts.

- [x] **Module 0**: Getting Started — Baseline CRUD & HTTP Semantics → [docs/module-00-setup.md](docs/module-00-setup.md)
- [x] **Module 1**: Resource Modeling & URI Design → [docs/module-01-resource-modeling.md](docs/module-01-resource-modeling.md)
- [x] **Module 2**: Validation & RFC 7807 Problem Details → [docs/module-02-validation.md](docs/module-02-validation.md)
- [ ] **Module 3**: Filtering, Sorting & Pagination
- [ ] **Module 4**: Conditional Requests & Caching (ETag / If-None-Match)
- [ ] **Module 5**: Partial Updates & Optimistic Concurrency (PATCH / If-Match)
- [ ] **Module 6**: Idempotent Creates (Idempotency-Key)
- [ ] **Module 7**: Content Negotiation & API Versioning
- [ ] **Module 8**: HATEOAS & Hypermedia Controls
- [ ] **Module 9**: Asynchronous Operations (202 Accepted & polling)
- [ ] **Module 10**: Authentication & Authorization (401 vs 403)
- [ ] **Module 11**: Rate Limiting & Throttling (429 + Retry-After)
- [ ] **Module 12**: OpenAPI Documentation & Contract Tests
- [ ] **Module 13**: REST Client & Resilience
- [ ] **Module 14**: CI Pipeline

## 🧭 Design Rules Used in This Lab

- Resources are nouns under `/api`; verbs live in the HTTP method.
- Resources reference each other by id and link; nested URIs are filtered views, not ownership.
- A request/response type is separate from the domain model.
- `POST` returns `201` with a `Location` header; `DELETE` returns `204`.
- Client errors use RFC 7807 `application/problem+json`.
- Unsafe operations are validated and mapped to meaningful status codes.
