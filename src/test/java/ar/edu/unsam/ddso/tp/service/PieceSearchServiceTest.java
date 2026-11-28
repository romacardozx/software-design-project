package ar.edu.unsam.ddso.tp.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.unsam.ddso.tp.dto.PageResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceSearchCriteriaDTO;
import ar.edu.unsam.ddso.tp.model.Piece;
import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;
import ar.edu.unsam.ddso.tp.repository.PieceRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class PieceSearchServiceTest {

    @Mock private PieceRepository pieceRepository;

    private PieceSearchService searchService;

    @BeforeEach
    void setUp() {
        searchService = new PieceSearchService(pieceRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void searchReturnsPaginatedPieceDtosSortedByDateDesc() {
        // Given
        Piece piece = Piece.create("Marcha", "Plaza de Mayo", LocalDate.of(1983, 12, 10));
        piece.setId(1L);
        Page<Piece> page = new PageImpl<>(List.of(piece), PageRequest.of(0, 10), 1);
        when(pieceRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(page);
        PieceSearchCriteriaDTO criteria =
                new PieceSearchCriteriaDTO(
                        "marcha",
                        null,
                        LocalDate.of(1980, 1, 1),
                        LocalDate.of(1990, 1, 1),
                        List.of("fotografia"));

        // When
        PageResponseDTO<PieceResponseDTO> result = searchService.search(criteria, 0, 10);

        // Then
        assertEquals(1, result.content().size());
        assertEquals("Marcha", result.content().get(0).name());
        assertEquals(0, result.page());
        assertEquals(10, result.size());
        assertEquals(1L, result.totalElements());
        assertEquals(1, result.totalPages());

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(pieceRepository).findAll(any(Specification.class), pageableCaptor.capture());
        assertEquals(0, pageableCaptor.getValue().getPageNumber());
        assertEquals(10, pageableCaptor.getValue().getPageSize());
    }

    @Test
    void searchRejectsNegativePageOrInvalidSize() {
        // Given
        PieceSearchCriteriaDTO empty =
                new PieceSearchCriteriaDTO(null, null, null, null, List.of());

        // When & Then
        assertThrows(DomainException.class, () -> searchService.search(empty, -1, 10));
        assertThrows(DomainException.class, () -> searchService.search(empty, 0, 0));
        assertThrows(DomainException.class, () -> searchService.search(empty, 0, 101));
    }

    @Test
    void searchRejectsInvertedDateRange() {
        // Given
        PieceSearchCriteriaDTO inverted =
                new PieceSearchCriteriaDTO(
                        null,
                        null,
                        LocalDate.of(1990, 1, 1),
                        LocalDate.of(1980, 1, 1),
                        List.of());

        // When & Then
        assertThrows(DomainException.class, () -> searchService.search(inverted, 0, 10));
    }
}
