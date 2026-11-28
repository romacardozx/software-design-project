package ar.edu.unsam.ddso.tp.dto;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

public record TagResponseDTO(
        Long id,
        String name,
        boolean active,
        @Nullable Instant deletedAt,
        Instant createdAt,
        Instant updatedAt) {}
