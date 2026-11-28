package ar.edu.unsam.ddso.tp.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;
import ar.edu.unsam.ddso.tp.model.exceptions.DuplicateDigitizationUrlException;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

class PieceTest {

    @Test
    void constructorTrimsNameAndNormalizesBlankDescriptionToNull() {
        // Given
        LocalDate date = LocalDate.of(1983, 12, 10);

        // When
        Piece piece = Piece.create("  Marcha  ", "   ", date);

        // Then
        assertEquals("Marcha", piece.getName());
        assertNull(piece.getDescription());
        assertEquals(date, piece.getPieceDate());
    }

    @Test
    void constructorRejectsBlankName() {
        // Given & When & Then
        assertThrows(
                DomainException.class, () -> Piece.create("  ", "desc", LocalDate.of(1980, 1, 1)));
    }

    @Test
    void addDigitizationAssociatesResourceAndRejectsDuplicateUrl() {
        // Given
        Piece piece = Piece.create("Carta abierta", "Documento", LocalDate.of(1978, 6, 15));

        // When
        Digitization digitization =
                piece.addDigitization("https://example.org/carta.pdf", "Frente");

        // Then
        assertEquals(1, piece.getDigitizations().size());
        assertEquals(piece, digitization.getPiece());
        assertThrows(
                DuplicateDigitizationUrlException.class,
                () -> piece.addDigitization("https://example.org/carta.pdf", "Copia"));
    }

    @Test
    void removeDigitizationRemovesMatchingIdOnly() {
        // Given
        Piece piece = Piece.create("Carta abierta", null, LocalDate.of(1978, 6, 15));
        Digitization digitization =
                piece.addDigitization("https://example.org/carta.pdf", "Frente");
        digitization.setId(10L);

        // When
        boolean removed = piece.removeDigitization(10L);
        boolean removedMissing = piece.removeDigitization(99L);

        // Then
        assertTrue(removed);
        assertFalse(removedMissing);
        assertTrue(piece.getDigitizations().isEmpty());
    }
}
