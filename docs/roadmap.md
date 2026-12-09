# REST Learning Roadmap

Module 0 is implemented and runnable. Every later module builds on the same
`/api/books` resource so the HTTP behaviour stays comparable across changes.

Each module has a copy-paste prompt in [../PLAN.md](../PLAN.md).

---

## Module 0 — Getting Started: Baseline CRUD & HTTP Semantics

- **Focus:** Methods, status codes, `Location`, problem details.
- **Implemented:** `GET/POST/PUT/DELETE /api/books`, in-memory repository, seeded data, MockMvc tests.
- **Guide:** [module-00-setup.md](module-00-setup.md)

## Module 1 — Resource Modeling & URI Design

- **Focus:** Nouns, hierarchy, and stable identifiers.
- **Implemented:** `Author` resource with `/api/authors` CRUD and `/api/authors/{id}/books`; books reference authors by id and expose a relative link.
- **Verify:** Both collections work; nesting is limited to filtered views, not containment.
- **Guide:** [module-01-resource-modeling.md](module-01-resource-modeling.md)

## Module 2 — Validation & RFC 7807 Problem Details

- **Focus:** Rejecting bad input with a predictable error contract.
- **Implemented:** Every error is `application/problem+json` with a stable `type` URI and `instance`; handlers cover validation (with an `errors` member), malformed JSON, `415` with `Accept`, and `405` with `Allow`.
- **Verify:** `400`, `405`, `409`, and `415` all return a problem body with a `type`; malformed JSON leaks no stack trace.
- **Guide:** [module-02-validation.md](module-02-validation.md)

## Module 3 — Filtering, Sorting & Pagination

- **Focus:** Collection query parameters and partial representations.
- **Work:** Add `?author=`, `?available=`, `?sort=title,asc`, `?page=&size=`; return pagination metadata and `Link` headers (`first`, `next`, `prev`, `last`).
- **Verify:** Invalid parameter values return `400`; page boundaries behave consistently.

## Module 4 — Conditional Requests & Caching

- **Focus:** `ETag`, `If-None-Match`, `If-Match`, `Cache-Control`.
- **Work:** Add validators to `GET /api/books/{id}`; return `304 Not Modified` when the representation is unchanged.
- **Verify:** A repeated `GET` with the returned ETag returns `304` and no body.

## Module 5 — Partial Updates & Optimistic Concurrency

- **Focus:** `PATCH` semantics and lost-update prevention.
- **Work:** Support JSON Merge Patch (`application/merge-patch+json`) and require `If-Match` on updates; return `412 Precondition Failed` and `428 Precondition Required` as appropriate.
- **Verify:** Two concurrent updates based on the same ETag: the second fails with `412`.

## Module 6 — Idempotent Creates

- **Focus:** Safe retries for `POST`.
- **Work:** Honour an `Idempotency-Key` header; replay the original response instead of creating a duplicate; return `409` for a key reused with a different payload.
- **Verify:** Repeating the same `POST` creates one resource and returns the same `201`.

## Module 7 — Content Negotiation & API Versioning

- **Focus:** `Accept`/`Content-Type` negotiation and versioning strategies.
- **Work:** Add an alternate representation (e.g. XML or a second JSON media type), return `406 Not Acceptable` when none is available, and implement header-based versioning.
- **Verify:** `Accept` variants return the right representation; an unsupported type yields `406`.

## Module 8 — HATEOAS & Hypermedia Controls

- **Focus:** Responses that describe available transitions.
- **Work:** Add `_links` (`self`, `collection`, `author`) with Spring HATEOAS and a root `/api` entry point.
- **Verify:** A client can discover the next action from the response alone.

## Module 9 — Asynchronous Operations

- **Focus:** Long-running work and the `202 Accepted` pattern.
- **Work:** Add `POST /api/books/{id}/loans` that returns `202`, a `Location` pointing to an operation resource, and a status endpoint (`processing` → `completed`); add `303 See Other` once done.
- **Verify:** Polling the operation resource reaches a terminal state with the created loan.

## Module 10 — Authentication & Authorization

- **Focus:** Identity vs permission.
- **Work:** Add HTTP Basic and an API-key filter, then a scoped token; distinguish `401 Unauthorized` (no/invalid credentials) from `403 Forbidden` (authenticated but not allowed).
- **Verify:** Missing credentials → `401` with `WWW-Authenticate`; insufficient role → `403`.

## Module 11 — Rate Limiting & Throttling

- **Focus:** Protecting the API and telling clients how to back off.
- **Work:** Add a per-client bucket and return `429 Too Many Requests` with `Retry-After` and rate-limit headers.
- **Verify:** Exceeding the limit yields `429`; waiting for `Retry-After` restores service.

## Module 12 — OpenAPI Documentation & Contract Tests

- **Focus:** Machine-readable contracts.
- **Work:** Add springdoc-openapi, document error responses and examples, and add contract tests that assert the generated schema.
- **Verify:** `/v3/api-docs` and `/swagger-ui.html` render; contract tests pass.

## Module 13 — REST Client & Resilience

- **Focus:** The client half of REST.
- **Work:** Call the API with `RestClient`; add timeouts, retries with backoff, and error mapping from `ProblemDetail`; test against WireMock.
- **Verify:** A simulated `503` is retried and eventually surfaces as a typed error.

## Module 14 — CI Pipeline

- **Focus:** Keeping the contract green.
- **Work:** Run `mvn -B verify` on every push and pull request; publish test reports; fail on broken tests.
- **Verify:** A deliberately failing test blocks the workflow.
