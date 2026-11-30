package ar.edu.unsam.ddso.tp.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ar.edu.unsam.ddso.tp.dto.DigitizationCreateRequestDTO;
import ar.edu.unsam.ddso.tp.dto.DigitizationResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceCreateRequestDTO;
import ar.edu.unsam.ddso.tp.dto.PieceResponseDTO;
import ar.edu.unsam.ddso.tp.exception.ResourceNotFoundException;
import ar.edu.unsam.ddso.tp.model.Digitization;
import ar.edu.unsam.ddso.tp.model.Piece;
import ar.edu.unsam.ddso.tp.model.Tag;
import ar.edu.unsam.ddso.tp.model.exceptions.InactiveTagException;
import ar.edu.unsam.ddso.tp.repository.DigitizationRepository;
import ar.edu.unsam.ddso.tp.repository.PieceRepository;
import ar.edu.unsam.ddso.tp.repository.TagRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class PieceServiceTest {

    @Mock private PieceRepository pieceRepository;
    @Mock private DigitizationRepository digitizationRepository;
    @Mock private TagRepository tagRepository;

    private PieceService pieceService;

    @BeforeEach
    void setUp() {
        pieceService = new PieceService(pieceRepository, digitizationRepository, tagRepository);
    }

    @Test
    void createPieceSavesAndReturnsDto() {
        // Given
        LocalDate date = LocalDate.of(1983, 12, 10);
        when(pieceRepository.save(any(Piece.class)))
                .thenAnswer(
                        inv -> {
                            Piece p = inv.getArgument(0);
                            p.setId(1L);
                            return p;
                        });

        // When
        PieceResponseDTO created =
                pieceService.createPiece(new PieceCreateRequestDTO("Marcha", "Plaza", date));

        // Then
        assertEquals(1L, created.id());
        assertEquals("Marcha", created.name());
        assertEquals("Plaza", created.description());
        assertEquals(date, created.pieceDate());
    }

    @Test
    void getByIdThrowsNotFoundWhenMissing() {
        // Given
        when(pieceRepository.findById(404L)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> pieceService.getById(404L));
    }

    @Test
    void addDigitizationDelegatesToPieceAndSaves() {
        // Given
        Piece piece = persistedPiece(1L);
        when(pieceRepository.findById(1L)).thenReturn(Optional.of(piece));
        when(digitizationRepository.save(any(Digitization.class)))
                .thenAnswer(
                        inv -> {
                            Digitization d = inv.getArgument(0);
                            d.setId(10L);
                            return d;
                        });

        // When
        DigitizationResponseDTO response =
                pieceService.addDigitization(
                        1L,
                        new DigitizationCreateRequestDTO("https://example.org/f1.jpg", "Frente"));

        // Then
        assertEquals(10L, response.id());
        assertEquals("https://example.org/f1.jpg", response.url());
        assertEquals("Frente", response.description());
    }

    @Test
    void listDigitizationsReturnsOrderedDtosForExistingPiece() {
        // Given
        Piece piece = persistedPiece(1L);
        Digitization digitization = Digitization.create(piece, "https://example.org/1.jpg", "Foto");
        digitization.setId(11L);
        when(pieceRepository.findById(1L)).thenReturn(Optional.of(piece));
        when(digitizationRepository.findByPieceIdOrderByIdAsc(1L))
                .thenReturn(List.of(digitization));

        // When
        List<DigitizationResponseDTO> result = pieceService.listDigitizations(1L);

        // Then
        assertEquals(1, result.size());
        assertEquals(11L, result.get(0).id());
    }

    @Test
    void addTagToDigitizationAssociatesActiveTag() {
        // Given
        Piece piece = persistedPiece(1L);
        Digitization digitization = Digitization.create(piece, "https://example.org/1.jpg", "Foto");
        digitization.setId(10L);
        Tag tag = Tag.create("fotografia");
        tag.setId(3L);
        when(pieceRepository.findById(1L)).thenReturn(Optional.of(piece));
        when(digitizationRepository.findByIdAndPieceId(10L, 1L))
                .thenReturn(Optional.of(digitization));
        when(tagRepository.findById(3L)).thenReturn(Optional.of(tag));
        when(digitizationRepository.save(digitization)).thenReturn(digitization);

        // When
        DigitizationResponseDTO updated = pieceService.addTagToDigitization(1L, 10L, 3L);

        // Then
        assertEquals(1, updated.tags().size());
        assertEquals("fotografia", updated.tags().get(0).name());
    }

    @Test
    void addTagToDigitizationRejectsInactiveTag() {
        // Given
        Piece piece = persistedPiece(1L);
        Digitization digitization = Digitization.create(piece, "https://example.org/1.jpg", "Foto");
        digitization.setId(10L);
        Tag inactiveTag = Tag.create("obsoleto");
        inactiveTag.setId(4L);
        inactiveTag.deactivate();
        when(pieceRepository.findById(1L)).thenReturn(Optional.of(piece));
        when(digitizationRepository.findByIdAndPieceId(10L, 1L))
                .thenReturn(Optional.of(digitization));
        when(tagRepository.findById(4L)).thenReturn(Optional.of(inactiveTag));

        // When & Then
        assertThrows(
                InactiveTagException.class, () -> pieceService.addTagToDigitization(1L, 10L, 4L));
    }

    @Test
    void removeTagFromDigitizationRemovesTagAndSaves() {
        // Given
        Piece piece = persistedPiece(1L);
        Digitization digitization = Digitization.create(piece, "https://example.org/1.jpg", "Foto");
        digitization.setId(10L);
        Tag tag = Tag.create("fotografia");
        tag.setId(3L);
        digitization.addTag(tag);
        when(pieceRepository.findById(1L)).thenReturn(Optional.of(piece));
        when(digitizationRepository.findByIdAndPieceId(10L, 1L))
                .thenReturn(Optional.of(digitization));
        when(tagRepository.findById(3L)).thenReturn(Optional.of(tag));
        when(digitizationRepository.save(digitization)).thenReturn(digitization);

        // When
        DigitizationResponseDTO updated = pieceService.removeTagFromDigitization(1L, 10L, 3L);

        // Then
        assertTrue(updated.tags().isEmpty());
    }

    @Test
    void addTagToDigitizationThrowsPieceNotFoundWhenPieceIsMissing() {
        // Given
        when(pieceRepository.findById(999L)).thenReturn(Optional.empty());

        // When
        ResourceNotFoundException exception =
                assertThrows(
                        ResourceNotFoundException.class,
                        () -> pieceService.addTagToDigitization(999L, 10L, 3L));

        // Then
        assertEquals("Piece not found with id: 999", exception.getMessage());
        verifyNoInteractions(digitizationRepository, tagRepository);
    }

    @Test
    void removeTagFromDigitizationThrowsPieceNotFoundWhenPieceIsMissing() {
        // Given
        when(pieceRepository.findById(999L)).thenReturn(Optional.empty());

        // When
        ResourceNotFoundException exception =
                assertThrows(
                        ResourceNotFoundException.class,
                        () -> pieceService.removeTagFromDigitization(999L, 10L, 3L));

        // Then
        assertEquals("Piece not found with id: 999", exception.getMessage());
        verifyNoInteractions(digitizationRepository, tagRepository);
    }

    @Test
    void removeDigitizationDeletesFromRepository() {
        // Given
        Piece piece = persistedPiece(1L);
        Digitization digitization = piece.addDigitization("https://example.org/1.jpg", "Foto");
        digitization.setId(10L);
        when(pieceRepository.findById(1L)).thenReturn(Optional.of(piece));
        when(digitizationRepository.findByIdAndPieceId(10L, 1L))
                .thenReturn(Optional.of(digitization));

        // When
        pieceService.removeDigitization(1L, 10L);

        // Then
        verify(digitizationRepository).delete(digitization);
        assertTrue(piece.getDigitizations().isEmpty());
    }

    private Piece persistedPiece(Long id) {
        Piece piece = Piece.create("Marcha", "Descripcion", LocalDate.of(1983, 12, 10));
        piece.setId(id);
        return piece;
    }
}
