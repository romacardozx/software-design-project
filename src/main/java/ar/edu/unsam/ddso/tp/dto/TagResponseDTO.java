package ar.edu.unsam.ddso.tp.dto;

import org.jspecify.annotations.Nullable;

import java.time.Instant;

public record TagResponseDTO(
        Long id,
        String name,
        boolean active,
        @Nullable Instant deletedAt,
        Instant createdAt,
        Instant updatedAt) {}
