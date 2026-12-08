package xsgao.restlab.book;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request body for creating or fully replacing a book.
 *
 * <p>A dedicated request type (rather than exposing the domain model) keeps the
 * wire contract stable and makes validation rules explicit. The author is
 * referenced by id; {@code @NotNull} enforces that the reference is present.
 */
public record BookRequest(
        @NotBlank @Size(max = 20) String isbn,
        @NotBlank @Size(max = 200) String title,
        @NotNull Long authorId,
        @NotNull @Min(1000) @Max(2100) Integer publishedYear) {
}
