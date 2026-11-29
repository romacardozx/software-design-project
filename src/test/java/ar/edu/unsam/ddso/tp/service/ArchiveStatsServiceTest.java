package ar.edu.unsam.ddso.tp.service;

import ar.edu.unsam.ddso.tp.dto.ArchiveStatsResponseDTO;
import ar.edu.unsam.ddso.tp.repository.DigitizationRepository;
import ar.edu.unsam.ddso.tp.repository.PieceRepository;
import ar.edu.unsam.ddso.tp.repository.TagRepository;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArchiveStatsServiceTest {

    @Mock
    private PieceRepository pieceRepository;

    @Mock
    private DigitizationRepository digitizationRepository;

    @Mock
    private TagRepository tagRepository;

    @Test
    @DisplayName("getStats calculates archive statistics and aggregates top tags correctly")
    void testGetStats() {
        // Given
        ArchiveStatsService service =
                new ArchiveStatsService(pieceRepository, digitizationRepository, tagRepository);

        when(pieceRepository.count()).thenReturn(10L);
        when(digitizationRepository.count()).thenReturn(15L);
        when(tagRepository.countByDeletedAtIsNull()).thenReturn(5L);
        when(pieceRepository.countPiecesWithDigitizations()).thenReturn(8L);

        List<Object[]> topRows = new ArrayList<>();
        topRows.add(new Object[] {"documento", 6L});
        topRows.add(new Object[] {"fotografia", 4L});
        when(tagRepository.findTopTagUsage()).thenReturn(topRows);

        // When
        ArchiveStatsResponseDTO result = service.getStats();

        // Then
        assertEquals(10L, result.totalPieces());
        assertEquals(15L, result.totalDigitizations());
        assertEquals(5L, result.totalActiveTags());
        assertEquals(8L, result.piecesWithDigitizations());
        assertEquals(2L, result.piecesWithoutDigitizations());
        assertEquals(2, result.topTagsUsage().size());
        assertEquals(6L, result.topTagsUsage().get("documento"));
        assertEquals(4L, result.topTagsUsage().get("fotografia"));
    }
}
