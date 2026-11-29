package ar.edu.unsam.ddso.tp.dto;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record ArchiveStatsResponseDTO(
        long totalPieces,
        long totalDigitizations,
        long totalActiveTags,
        long piecesWithDigitizations,
        long piecesWithoutDigitizations,
        Map<String, Long> topTagsUsage
) {

    public ArchiveStatsResponseDTO {
        topTagsUsage = Collections.unmodifiableMap(new LinkedHashMap<>(topTagsUsage));
    }
}
