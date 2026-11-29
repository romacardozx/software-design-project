package ar.edu.unsam.ddso.tp.dto;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ArchiveStatsResponseDTOTest {

    @Test
    void copiesTopTagsUsageAndExposesAnUnmodifiableMap() {
        // Given
        Map<String, Long> topTagsUsage = new LinkedHashMap<>();
        topTagsUsage.put("documento", 6L);
        topTagsUsage.put("fotografia", 4L);
        ArchiveStatsResponseDTO response =
                new ArchiveStatsResponseDTO(1, 1, 1, 1, 0, topTagsUsage);

        // When
        topTagsUsage.put("grabado", 2L);

        // Then
        assertEquals(Map.of("documento", 6L, "fotografia", 4L), response.topTagsUsage());
        assertEquals(
                List.of("documento", "fotografia"), List.copyOf(response.topTagsUsage().keySet()));
        assertThrows(
                UnsupportedOperationException.class,
                () -> response.topTagsUsage().put("fotografia", 4L));
    }
}
