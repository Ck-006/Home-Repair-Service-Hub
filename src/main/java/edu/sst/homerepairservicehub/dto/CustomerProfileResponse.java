package edu.sst.homerepairservicehub.dto;

import java.time.Instant;
import java.util.List;

public record CustomerProfileResponse(
        Long id,
        String name,
        String email,
        String description,
        List<String> tags,
        Instant createdAt,
        Instant updatedAt
) {
}
