package xsgao.restlab.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Translates exceptions into RFC 7807 (obsoleted by RFC 9457) {@link ProblemDetail}
 * responses.
 *
 * <p>Every error response carries {@code application/problem+json} with
 * {@code type}, {@code title}, {@code status}, {@code detail}, and
 * {@code instance} (the request URI), so clients have one predictable error
 * shape to parse.
 *
 * <p>{@code type} is a stable URI: clients branch on it, while {@code title} and
 * {@code detail} are human-readable text that may be reworded. Using
 * {@code about:blank} for every error (Spring's default) would leave clients
 * matching on status codes alone.
 *
 * <p>Ordered ahead of Spring's built-in {@code ProblemDetailsExceptionHandler}
 * so the handlers below win over the generic framework wording.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final String TYPE_PREFIX = "https://restlab.local/problems/";

    private static final URI VALIDATION_TYPE = URI.create(TYPE_PREFIX + "validation");
    private static final URI NOT_FOUND_TYPE = URI.create(TYPE_PREFIX + "not-found");
    private static final URI CONFLICT_TYPE = URI.create(TYPE_PREFIX + "conflict");
    private static final URI UNKNOWN_AUTHOR_TYPE = URI.create(TYPE_PREFIX + "unknown-author");
    private static final URI MALFORMED_JSON_TYPE = URI.create(TYPE_PREFIX + "malformed-json");
    private static final URI UNSUPPORTED_MEDIA_TYPE_TYPE =
            URI.create(TYPE_PREFIX + "unsupported-media-type");
    private static final URI METHOD_NOT_ALLOWED_TYPE =
            URI.create(TYPE_PREFIX + "method-not-allowed");

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail handleNotFound(ResourceNotFoundException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, NOT_FOUND_TYPE, "Resource not found",
                exception.getMessage(), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ProblemDetail handleUnknownPath(NoResourceFoundException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, NOT_FOUND_TYPE, "Resource not found",
                "No resource is exposed at " + request.getRequestURI(), request);
    }

    @ExceptionHandler(DuplicateIsbnException.class)
    ProblemDetail handleDuplicateIsbn(DuplicateIsbnException exception, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, CONFLICT_TYPE, "Duplicate ISBN",
                exception.getMessage(), request);
    }

    @ExceptionHandler(AuthorHasBooksException.class)
    ProblemDetail handleAuthorHasBooks(AuthorHasBooksException exception, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, CONFLICT_TYPE, "Author has books",
                exception.getMessage(), request);
    }

    @ExceptionHandler(UnknownAuthorException.class)
    ProblemDetail handleUnknownAuthor(UnknownAuthorException exception, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, UNKNOWN_AUTHOR_TYPE, "Unknown author",
                exception.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handleValidation(MethodArgumentNotValidException exception,
                                   HttpServletRequest request) {
        // Field -> message, so clients can highlight inputs instead of parsing detail.
        Map<String, String> errors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                errors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        String detail = errors.entrySet().stream()
                .map(entry -> entry.getKey() + " " + entry.getValue())
                .collect(Collectors.joining("; "));
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, VALIDATION_TYPE,
                "Validation failed", detail, request);
        // RFC 9457 extension members are allowed alongside the standard ones.
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handleUnreadableBody(HttpMessageNotReadableException exception,
                                       HttpServletRequest request) {
        // Deliberately generic: the Jackson cause message can expose class names
        // and parser internals. Clients get enough to fix the request, not a stack trace.
        return problem(HttpStatus.BAD_REQUEST, MALFORMED_JSON_TYPE, "Malformed JSON",
                "The request body is not valid JSON or does not match the expected schema.",
                request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ProblemDetail> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException exception, HttpServletRequest request) {
        String supported = exception.getSupportedMediaTypes().stream()
                .map(MediaType::toString)
                .collect(Collectors.joining(", "));
        String received = exception.getContentType() != null
                ? exception.getContentType().toString()
                : "none";
        ProblemDetail problem = problem(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                UNSUPPORTED_MEDIA_TYPE_TYPE, "Unsupported media type",
                "Content-Type " + received + " is not supported; use one of: " + supported,
                request);
        // RFC 9110 §15.5.16: a 415 response may list acceptable types in Accept.
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .header(HttpHeaders.ACCEPT, supported)
                .body(problem);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ProblemDetail> handleMethodNotAllowed(
            HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
        Set<HttpMethod> supported = exception.getSupportedHttpMethods();
        String detail = exception.getMethod() + " is not supported for this resource";
        if (supported != null && !supported.isEmpty()) {
            detail += "; allowed: " + supported.stream()
                    .map(HttpMethod::name)
                    .collect(Collectors.joining(", "));
        }
        ProblemDetail problem = problem(HttpStatus.METHOD_NOT_ALLOWED,
                METHOD_NOT_ALLOWED_TYPE, "Method not allowed", detail, request);
        ResponseEntity.BodyBuilder response = ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED);
        if (supported != null) {
            // RFC 9110 §15.5.6: a 405 response must advertise the allowed methods.
            response.allow(supported.toArray(HttpMethod[]::new));
        }
        return response.body(problem);
    }

    private static ProblemDetail problem(HttpStatus status, URI type, String title,
                                         String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(type);
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        return problem;
    }
}
