package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Partial update payload for {@code CustomerProfile}.
 * Omitted fields and explicit {@code null} values leave the corresponding existing field unchanged.
 */
public record CustomerProfilePatchRequest(
        @Pattern(regexp = "(?s).*\\S.*", message = "name must not be blank")
        @Size(max = 120, message = "name must be at most 120 characters")
        String name,

        @Pattern(regexp = "(?s).*\\S.*", message = "email must not be blank")
        @Email(message = "email must be a valid email address")
        @Size(max = 255, message = "email must be at most 255 characters")
        String email,

        @Pattern(regexp = "(?s).*\\S.*", message = "description must not be blank")
        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description,

        @Size(min = 1, message = "tags must contain at least one tag")
        List<@NotBlank(message = "tag must not be blank") @Size(max = 64, message = "tag must be at most 64 characters") String> tags
) {
}
