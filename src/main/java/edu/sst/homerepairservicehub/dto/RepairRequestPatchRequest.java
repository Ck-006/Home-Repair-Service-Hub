package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Partial update payload for {@code RepairRequest}.
 * Omitted fields and explicit {@code null} values leave the corresponding existing field unchanged.
 */
public record RepairRequestPatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "title must not be blank")
        @Size(max = 150, message = "title must be at most 150 characters")
        String title,

        @Pattern(regexp = "(?s).*\\S.*", message = "description must not be blank")
        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description,

        @Size(min = 1, message = "tags must contain at least one tag")
        List<@NotBlank(message = "tag must not be blank") @Size(max = 64, message = "tag must be at most 64 characters") String> tags,

        @Positive(message = "ownerId must be positive")
        Long ownerId
) {
}
