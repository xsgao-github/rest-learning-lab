# Module 2: Validation & RFC 7807 Problem Details

## Topic

Giving every failure the same machine-readable shape, so a client can branch on
a stable `type` URI instead of matching status codes or English text.

## Key REST / HTTP Concepts

- **One error media type**: failures are `application/problem+json`, not
  `application/json` and not HTML. RFC 7807 defines the members; RFC 9457
  supersedes it with the same wire format.
- **`type` is for machines, `title`/`detail` are for humans**: clients match on
  `type` (`https://restlab.local/problems/validation`); wording may change
  without breaking them.
- **`about:blank` is a legal but useless `type`**: Spring's default reuses it
  for every error, which forces clients to fall back to status codes.
- **`instance` identifies this occurrence**: the request URI, so a client can
  correlate the error with the call it made.
- **Extension members are allowed**: `errors` maps field names to messages
  (RFC 9457 §3.2), so a client can highlight inputs without parsing `detail`.
- **`405` must carry `Allow`** (RFC 9110 §15.5.6): the response states which
  methods the resource does support.
- **`415` may carry `Accept`** (RFC 9110 §15.5.16): the response advertises
  the media types the endpoint can parse.
- **Do not leak internals**: a malformed body returns a fixed message, never a
  Jackson parser message, class name, or stack trace.

## What Changed

- `ApiExceptionHandler` now sets a stable `type`, a `title`, and `instance` on
  every `ProblemDetail`.
- New handlers: `HttpMessageNotReadableException` (`400`), unsupported media
  type (`415`), unsupported method (`405`), and `NoResourceFoundException`
  (`404` for unknown paths).
- `MethodArgumentNotValidException` adds an `errors` extension member.
- `BookRequest` and `AuthorRequest` already carry Bean Validation
  constraints; this module is about the error contract around them.
- `@Order(Ordered.HIGHEST_PRECEDENCE)` puts the advice ahead of Spring's
  built-in `ProblemDetailsExceptionHandler`.

## Template Code

### Stable problem types

```java
private static final String TYPE_PREFIX = "https://restlab.local/problems/";

private static final URI VALIDATION_TYPE = URI.create(TYPE_PREFIX + "validation");
private static final URI MALFORMED_JSON_TYPE = URI.create(TYPE_PREFIX + "malformed-json");
private static final URI UNSUPPORTED_MEDIA_TYPE_TYPE =
        URI.create(TYPE_PREFIX + "unsupported-media-type");
private static final URI METHOD_NOT_ALLOWED_TYPE =
        URI.create(TYPE_PREFIX + "method-not-allowed");
```

### Shared problem factory

```java
private static ProblemDetail problem(HttpStatus status, URI type, String title,
                                     String detail, HttpServletRequest request) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setType(type);
    problem.setTitle(title);
    problem.setInstance(URI.create(request.getRequestURI()));
    return problem;
}
```

### Validation with field errors

```java
@ExceptionHandler(MethodArgumentNotValidException.class)
ProblemDetail handleValidation(MethodArgumentNotValidException exception,
                               HttpServletRequest request) {
    Map<String, String> errors = new LinkedHashMap<>();
    exception.getBindingResult().getFieldErrors().forEach(error ->
            errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
    String detail = errors.entrySet().stream()
            .map(entry -> entry.getKey() + " " + entry.getValue())
            .collect(Collectors.joining("; "));
    ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, VALIDATION_TYPE,
            "Validation failed", detail, request);
    problem.setProperty("errors", errors);
    return problem;
}
```

### Malformed JSON without internals

```java
@ExceptionHandler(HttpMessageNotReadableException.class)
ProblemDetail handleUnreadableBody(HttpMessageNotReadableException exception,
                                   HttpServletRequest request) {
    return problem(HttpStatus.BAD_REQUEST, MALFORMED_JSON_TYPE, "Malformed JSON",
            "The request body is not valid JSON or does not match the expected schema.",
            request);
}
```

### 415 advertises parseable types

```java
return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
        .header(HttpHeaders.ACCEPT, supported)
        .body(problem);
```

### 405 advertises allowed methods

```java
ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED);
if (supported != null) {
    response.allow(supported.toArray(HttpMethod[]::new));
}
return response.body(problem);
```

## Endpoints

No paths or methods changed. The error responses did.

| Situation | Status | `type` suffix | Extra |
| --- | --- | --- | --- |
| Failed Bean Validation | `400` | `validation` | `errors` member |
| Body is not valid JSON | `400` | `malformed-json` | generic `detail` |
| Unknown `authorId` | `400` | `unknown-author` | |
| Missing resource / unknown path | `404` | `not-found` | |
| Duplicate ISBN / author has books | `409` | `conflict` | |
| Wrong `Content-Type` | `415` | `unsupported-media-type` | `Accept` header |
| Unsupported method | `405` | `method-not-allowed` | `Allow` header |

## Verification

```bash
mvn clean verify
mvn spring-boot:run
```

With the server running:

```bash
# Bean Validation -> 400 with type ".../validation" and an errors member
curl -i -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"isbn":"","title":"","publishedYear":900}'

# Malformed JSON -> 400 with type ".../malformed-json", no stack trace
curl -i -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"isbn": '

# Wrong content type -> 415 with an Accept header
curl -i -X POST http://localhost:8080/api/books \
  -H "Content-Type: text/plain" \
  -d 'not json'

# Unsupported method -> 405 with an Allow header
curl -i -X PATCH http://localhost:8080/api/books/1

# Duplicate ISBN -> 409
curl -i -X POST http://localhost:8080/api/books \
  -H "Content-Type: application/json" \
  -d '{"isbn":"978-0134685991","title":"Effective Java","authorId":1,"publishedYear":2018}'
```

Expected: every response above is `Content-Type: application/problem+json`
with `type`, `title`, `status`, `detail`, and `instance`. The `400` validation
body also has `errors`, the `415` carries `Accept`, and the `405` carries
`Allow`.
