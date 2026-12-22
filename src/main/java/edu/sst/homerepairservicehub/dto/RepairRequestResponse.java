package edu.sst.homerepairservicehub.dto;

import java.time.Instant;
import java.util.List;

public record RepairRequestResponse(
        Long id,
        String title,
        String description,
        List<String> tags,
        Long ownerId,
        String ownerName,
        Instant createdAt,
        Instant updatedAt
) {
}
