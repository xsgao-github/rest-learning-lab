package xsgao.restlab.author;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request body for creating or fully replacing an author.
 *
 * <p>Kept separate from {@link Author} so validation rules live on the wire
 * contract rather than the domain model.
 */
public record AuthorRequest(
        @NotBlank @Size(max = 120) String name) {
}
