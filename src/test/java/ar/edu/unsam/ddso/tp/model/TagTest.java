package ar.edu.unsam.ddso.tp.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;

import org.junit.jupiter.api.Test;

class TagTest {

    @Test
    void constructorNormalizesNameToTrimmedLowercase() {
        // Given & When
        Tag tag = Tag.create("  Fotografia  ");

        // Then
        assertEquals("fotografia", tag.getName());
        assertTrue(tag.isActive());
        assertNull(tag.getDeletedAt());
    }

    @Test
    void constructorRejectsBlankName() {
        // Given & When & Then
        assertThrows(DomainException.class, () -> Tag.create("   "));
    }

    @Test
    void constructorRejectsNameExceedingMaxLength() {
        // Given
        String longName = "a".repeat(51);

        // When & Then
        assertThrows(DomainException.class, () -> Tag.create(longName));
    }

    @Test
    void renameNormalizesAndUpdatesName() {
        // Given
        Tag tag = Tag.create("prensa");

        // When
        tag.rename("  Prensa Grafica ");

        // Then
        assertEquals("prensa grafica", tag.getName());
    }

    @Test
    void deactivateAndActivateToggleDeletedAt() {
        // Given
        Tag tag = Tag.create("audio");

        // When
        tag.deactivate();

        // Then
        assertFalse(tag.isActive());
        assertNotNull(tag.getDeletedAt());

        // When
        tag.activate();

        // Then
        assertTrue(tag.isActive());
        assertNull(tag.getDeletedAt());
    }

    @Test
    void equalsMatchesByIdWhenPersistedOrByNameWhenTransient() {
        // Given
        Tag first = Tag.create("documento");
        first.setId(1L);
        Tag second = Tag.create("otro");
        second.setId(1L);
        Tag transientA = Tag.create("prensa");
        Tag transientB = Tag.create("PRENSA");

        // Then
        assertEquals(first, second);
        assertEquals(transientA, transientB);
        assertEquals(transientA.hashCode(), transientB.hashCode());
    }
}
