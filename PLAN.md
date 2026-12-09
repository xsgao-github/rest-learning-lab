# Implementation Plan & Claude Code Prompts

Execute this plan module-by-module. Paste the prompt for each milestone into Claude Code, review the diff, run the verification step, and commit before moving on.

Module 0 is already implemented. The prompts below describe the increments for Modules 1–14. The detailed plan lives in [docs/roadmap.md](docs/roadmap.md).

---

<a id="module-0"></a>
## Module 0: Getting Started — Baseline CRUD & HTTP Semantics

**Status:** Implemented.

**Guide:** [docs/module-00-setup.md](docs/module-00-setup.md)

### Verification
- `mvn clean verify` passes.
- `mvn spring-boot:run`, then `GET /api/books` returns four seeded books.
- `POST /api/books` returns `201` with a `Location` header; a missing id returns `404` `application/problem+json`.

---

<a id="module-1"></a>
## Module 1: Resource Modeling & URI Design

**Status:** Implemented.

**Guide:** [docs/module-01-resource-modeling.md](docs/module-01-resource-modeling.md)

### Prompt to Use
> "Add an `Author` resource alongside `Book`. Create `GET/POST /api/authors`, `GET/PUT/DELETE /api/authors/{id}`, and `GET /api/authors/{id}/books`. Give `Book` an `authorId` foreign key and expose the author as a link rather than embedding it. Keep the existing `/api/books` contract working. Add controller and service tests."

### Verification
- Author CRUD works; `/api/authors/{id}/books` returns only that author's books.
- Nested URIs are used only for true containment; books remain addressable at `/api/books/{id}`.

---

<a id="module-2"></a>
## Module 2: Validation & RFC 7807 Problem Details

**Status:** Implemented.

**Guide:** [docs/module-02-validation.md](docs/module-02-validation.md)

### Prompt to Use
> "Harden the error contract. Add Bean Validation to all request records, give each `ProblemDetail` a stable `type` URI (e.g. `https://restlab.local/problems/validation`), and add handlers for malformed JSON (`HttpMessageNotReadableException`), unsupported media type (`415`), and unsupported method (`405`). Ensure every error response is `application/problem+json` and includes `type`, `title`, `status`, and `detail`. Add MockMvc tests for each status."

### Verification
- `400`, `405`, `409`, and `415` all return a problem+json body with a `type`.
- Malformed JSON does not leak a stack trace.

---

<a id="module-3"></a>
## Module 3: Filtering, Sorting & Pagination

### Prompt to Use
> "Turn `GET /api/books` into a queryable collection. Support `author`, `available`, `sort` (e.g. `title,asc`), `page`, and `size` query parameters. Return a paged body with `content`, `page`, `size`, `totalElements`, and `totalPages`, plus RFC 8288 `Link` headers for `first`, `next`, `prev`, and `last`. Reject unknown sort fields and out-of-range pages with `400`. Add tests for filters, sorting, and page boundaries."

### Verification
- Filters and sorting return the expected subsets.
- `Link` headers are present and usable; invalid parameters return `400`.

---

<a id="module-4"></a>
## Module 4: Conditional Requests & Caching

### Prompt to Use
> "Add validators to `GET /api/books/{id}`. Compute a strong `ETag` from the representation, return it in the `ETag` header, and honour `If-None-Match` with `304 Not Modified` and no body. Add `Cache-Control` and support `HEAD`. Add tests for the `200` → `304` transition and for a changed representation producing a new ETag."

### Verification
- A repeated `GET` with the returned ETag returns `304` and no body.
- Updating a book changes its ETag.

---

<a id="module-5"></a>
## Module 5: Partial Updates & Optimistic Concurrency

### Prompt to Use
> "Add `PATCH /api/books/{id}` supporting `application/merge-patch+json`. Require `If-Match` on `PATCH` and `PUT`; return `428 Precondition Required` when it is absent and `412 Precondition Failed` when the ETag does not match. Keep `PUT` as full replacement. Add tests for a successful merge patch and for the lost-update scenario."

### Verification
- A `PATCH` with the current ETag succeeds; a stale `If-Match` returns `412`.
- A missing `If-Match` on an update returns `428`.

---

<a id="module-6"></a>
## Module 6: Idempotent Creates

### Prompt to Use
> "Make `POST /api/books` safe to retry. Read an optional `Idempotency-Key` header, persist the key with the original response, and replay that response for a repeated key. Return `409 Conflict` if the same key is reused with a different payload. Add an in-memory key store and tests for replay and payload mismatch."

### Verification
- Repeating an identical `POST` with the same key creates one book and returns the same `201`.
- Reusing the key with a different body returns `409`.

---

<a id="module-7"></a>
## Module 7: Content Negotiation & API Versioning

### Prompt to Use
> "Add a second representation for books (e.g. `application/vnd.restlab.book-v2+json`) and negotiate it via `Accept`, returning `406 Not Acceptable` when no supported type matches. Add header-based versioning (`X-API-Version: 2`) for the v2 shape. Ensure request `Content-Type` is validated with `415`. Add tests for `200`, `406`, and `415`."

### Verification
- `Accept` variants return the correct representation.
- Unsupported `Accept` returns `406`; unsupported request `Content-Type` returns `415`.

---

<a id="module-8"></a>
## Module 8: HATEOAS & Hypermedia Controls

### Prompt to Use
> "Add Spring HATEOAS. Return book representations with `_links` for `self`, `collection`, and `author`. Add a root `GET /api` entry point linking to `books` and `authors`. Use `LinkRelation` conventions and keep links absolute. Add tests asserting the link structure."

### Verification
- A client can navigate from `/api` to a book and its author using only links.
- Link relations are consistent across collection and member responses.

---

<a id="module-9"></a>
## Module 9: Asynchronous Operations

### Prompt to Use
> "Add `POST /api/books/{id}/loans` for checking out a book. Return `202 Accepted` with a `Location` header pointing at an operation resource, process the loan asynchronously, and expose `GET /api/operations/{id}` with `processing` and `completed` states. When complete, return `303 See Other` to the created loan. Add tests for polling and terminal state."

### Verification
- The checkout returns `202` and a `Location`.
- Polling the operation reaches `completed` with the loan link.

---

<a id="module-10"></a>
## Module 10: Authentication & Authorization

### Prompt to Use
> "Add authentication and authorization. Implement an API-key filter and HTTP Basic for machine clients, plus a scope/role model (`reader`, `writer`, `admin`). Distinguish `401 Unauthorized` (missing/invalid credentials, include `WWW-Authenticate`) from `403 Forbidden` (authenticated but insufficient role). Protect writes with `writer` and deletes with `admin`. Add tests for both statuses."

### Verification
- No credentials → `401` with `WWW-Authenticate`.
- Valid `reader` attempting a write → `403`.
- `writer` can create/update; `admin` can delete.

---

<a id="module-11"></a>
## Module 11: Rate Limiting & Throttling

### Prompt to Use
> "Add per-client rate limiting using a token-bucket filter keyed by API key or client IP. Return `429 Too Many Requests` with `Retry-After`, `RateLimit-Limit`, `RateLimit-Remaining`, and `RateLimit-Reset` headers. Make the limits configurable. Add tests using a small bucket."

### Verification
- Exceeding the limit returns `429` with `Retry-After`.
- Waiting the advertised time restores normal responses.

---

<a id="module-12"></a>
## Module 12: OpenAPI Documentation & Contract Tests

### Prompt to Use
> "Add springdoc-openapi. Document all endpoints, request/response schemas, error responses, and examples. Expose `/v3/api-docs` and `/swagger-ui.html`. Add contract tests that assert the generated schema includes the documented status codes and problem+json responses."

### Verification
- OpenAPI JSON and Swagger UI render.
- Contract tests fail if a documented response or schema disappears.

---

<a id="module-13"></a>
## Module 13: REST Client & Resilience

### Prompt to Use
> "Add a `RestClient`-based client for the book API. Configure connect/read timeouts, retry idempotent requests with exponential backoff, and translate `ProblemDetail` responses into typed exceptions. Test against WireMock for success, `404`, `503` with retry, and timeout. Add a small CLI command that exercises the client."

### Verification
- A simulated `503` is retried and then surfaces as a typed error.
- Timeouts are bounded and reported clearly.

---

<a id="module-14"></a>
## Module 14: CI Pipeline

### Prompt to Use
> "Finalize `.github/workflows/ci.yml` to run on push and pull request: check out, set up Java 25 with Maven cache, run `mvn -B verify`, and publish the surefire reports. Ensure a failing test fails the build."

### Verification
- The workflow passes on `main`.
- A deliberately failing test blocks the workflow.
