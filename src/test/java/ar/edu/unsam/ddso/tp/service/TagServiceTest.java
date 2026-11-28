package ar.edu.unsam.ddso.tp.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.unsam.ddso.tp.dto.TagRequestDTO;
import ar.edu.unsam.ddso.tp.dto.TagResponseDTO;
import ar.edu.unsam.ddso.tp.exception.ResourceNotFoundException;
import ar.edu.unsam.ddso.tp.model.Tag;
import ar.edu.unsam.ddso.tp.model.exceptions.DuplicateTagNameException;
import ar.edu.unsam.ddso.tp.repository.TagRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class TagServiceTest {

    @Mock private TagRepository tagRepository;

    private TagService tagService;

    @BeforeEach
    void setUp() {
        tagService = new TagService(tagRepository);
    }

    @Test
    void listActiveReturnsOnlyActiveTagsMappedToDto() {
        // Given
        Tag tag = persistedTag(1L, "fotografia");
        when(tagRepository.findByDeletedAtIsNullOrderByNameAsc()).thenReturn(List.of(tag));

        // When
        List<TagResponseDTO> result = tagService.listActive();

        // Then
        assertEquals(1, result.size());
        assertEquals("fotografia", result.get(0).name());
        assertTrue(result.get(0).active());
    }

    @Test
    void createNormalizesNameAndPersistsTag() {
        // Given
        when(tagRepository.existsByName("derechos-humanos")).thenReturn(false);
        when(tagRepository.save(any(Tag.class)))
                .thenAnswer(
                        inv -> {
                            Tag saved = inv.getArgument(0);
                            saved.setId(5L);
                            return saved;
                        });

        // When
        TagResponseDTO created = tagService.create(new TagRequestDTO("  Derechos-Humanos "));

        // Then
        assertEquals(5L, created.id());
        assertEquals("derechos-humanos", created.name());
        assertTrue(created.active());
    }

    @Test
    void createThrowsDuplicateExceptionWhenNameAlreadyExists() {
        // Given
        when(tagRepository.existsByName("prensa")).thenReturn(true);

        // When & Then
        assertThrows(
                DuplicateTagNameException.class,
                () -> tagService.create(new TagRequestDTO("PRENSA")));
        verify(tagRepository, never()).save(any());
    }

    @Test
    void renameUpdatesTagNameWhenUnique() {
        // Given
        Tag tag = persistedTag(2L, "prensa");
        when(tagRepository.findById(2L)).thenReturn(Optional.of(tag));
        when(tagRepository.existsByNameAndIdNot("prensa-grafica", 2L)).thenReturn(false);
        when(tagRepository.save(tag)).thenReturn(tag);

        // When
        TagResponseDTO renamed = tagService.rename(2L, new TagRequestDTO("Prensa-Grafica"));

        // Then
        assertEquals("prensa-grafica", renamed.name());
    }

    @Test
    void deactivateAndActivateUpdateTagState() {
        // Given
        Tag tag = persistedTag(3L, "audio");
        when(tagRepository.findById(3L)).thenReturn(Optional.of(tag));
        when(tagRepository.save(tag)).thenReturn(tag);

        // When
        TagResponseDTO deactivated = tagService.deactivate(3L);
        TagResponseDTO reactivated = tagService.activate(3L);

        // Then
        assertFalse(deactivated.active());
        assertTrue(reactivated.active());
    }

    @Test
    void getByIdThrowsNotFoundWhenMissing() {
        // Given
        when(tagRepository.findById(99L)).thenReturn(Optional.empty());

        // When & Then
        assertThrows(ResourceNotFoundException.class, () -> tagService.getById(99L));
    }

    private Tag persistedTag(Long id, String name) {
        Tag tag = Tag.create(name);
        tag.setId(id);
        return tag;
    }
}
