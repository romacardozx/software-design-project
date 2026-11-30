package ar.edu.unsam.ddso.tp.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;
import ar.edu.unsam.ddso.tp.model.exceptions.InactiveTagException;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

class DigitizationTest {

    @Test
    void constructorValidatesHttpOrHttpsUrlAndNonBlankDescription() {
        // Given
        Piece piece = Piece.create("Entrevista", null, LocalDate.of(1985, 4, 22));

        // When
        Digitization digitization =
                Digitization.create(
                        piece, "  https://example.org/audio.mp3  ", "  Audio completo ");

        // Then
        assertEquals("https://example.org/audio.mp3", digitization.getUrl());
        assertEquals("Audio completo", digitization.getDescription());
    }

    @Test
    void constructorRejectsNonHttpSchemeAndMalformedUrls() {
        // Given
        Piece piece = Piece.create("Entrevista", null, LocalDate.of(1985, 4, 22));

        // When & Then
        assertThrows(
                DomainException.class,
                () -> Digitization.create(piece, "ftp://example.org/file.mp3", "Audio"));
        assertThrows(DomainException.class, () -> Digitization.create(piece, "not a url", "Audio"));
        assertThrows(
                DomainException.class,
                () -> Digitization.create(piece, "https://example.org/a.mp3", "   "));
    }

    @Test
    void addTagAcceptsActiveTagAndIsIdempotent() {
        // Given
        Piece piece = Piece.create("Foto", null, LocalDate.of(1983, 12, 10));
        Digitization digitization = Digitization.create(piece, "https://example.org/1.jpg", "Foto");
        Tag tag = Tag.create("fotografia");
        tag.setId(1L);

        // When
        digitization.addTag(tag);
        digitization.addTag(tag);

        // Then
        assertEquals(1, digitization.getTags().size());
        assertTrue(digitization.getTags().contains(tag));
    }

    @Test
    void addTagRejectsInactiveTag() {
        // Given
        Piece piece = Piece.create("Foto", null, LocalDate.of(1983, 12, 10));
        Digitization digitization = Digitization.create(piece, "https://example.org/1.jpg", "Foto");
        Tag inactiveTag = Tag.create("obsoleto");
        inactiveTag.deactivate();

        // When & Then
        assertThrows(InactiveTagException.class, () -> digitization.addTag(inactiveTag));
    }

    @Test
    void removeTagRemovesAssociation() {
        // Given
        Piece piece = Piece.create("Foto", null, LocalDate.of(1983, 12, 10));
        Digitization digitization = Digitization.create(piece, "https://example.org/1.jpg", "Foto");
        Tag tag = Tag.create("fotografia");
        tag.setId(1L);
        digitization.addTag(tag);

        // When
        digitization.removeTag(tag);

        // Then
        assertTrue(digitization.getTags().isEmpty());
    }

    @Test
    void removeTagDoesNothingWhenTagIsNotAssociated() {
        // Given
        Piece piece = Piece.create("Foto", null, LocalDate.of(1983, 12, 10));
        Digitization digitization = Digitization.create(piece, "https://example.org/1.jpg", "Foto");
        Tag associatedTag = Tag.create("fotografia");
        associatedTag.setId(1L);
        Tag otherTag = Tag.create("audio");
        otherTag.setId(2L);
        digitization.addTag(associatedTag);

        // When
        digitization.removeTag(otherTag);

        // Then
        assertEquals(1, digitization.getTags().size());
        assertTrue(digitization.getTags().contains(associatedTag));
    }
}
