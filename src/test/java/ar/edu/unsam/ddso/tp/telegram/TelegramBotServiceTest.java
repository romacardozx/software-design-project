package ar.edu.unsam.ddso.tp.telegram;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.unsam.ddso.tp.dto.DigitizationResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PageResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceSearchCriteriaDTO;
import ar.edu.unsam.ddso.tp.dto.TagResponseDTO;
import ar.edu.unsam.ddso.tp.service.PieceSearchService;
import ar.edu.unsam.ddso.tp.service.TagService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@ExtendWith(MockitoExtension.class)
class TelegramBotServiceTest {

    @Mock private PieceSearchService pieceSearchService;
    @Mock private TagService tagService;

    private TelegramBotService botService;

    @BeforeEach
    void setUp() {
        TelegramBotProperties properties =
                new TelegramBotProperties(false, "", "https://api.telegram.org", 5);
        botService = new TelegramBotService(pieceSearchService, tagService, properties);
    }

    @Test
    void helpCommandReturnsUsageInstructionsAndTagGuide() {
        // When
        String reply = botService.handleMessage("/help");

        // Then
        assertTrue(reply.contains("/buscar"));
        assertTrue(reply.contains("/tags"));
        assertTrue(reply.contains("tag:fotografia"));
        assertTrue(reply.contains("#fotografia"));
    }

    @Test
    void tagsCommandListsActiveTagsWithUsageExamples() {
        // Given
        Instant now = Instant.now();
        when(tagService.listActive())
                .thenReturn(
                        List.of(
                                new TagResponseDTO(1L, "audio", true, null, now, now),
                                new TagResponseDTO(2L, "fotografia", true, null, now, now)));

        // When
        String reply = botService.handleMessage("/tags");

        // Then
        assertTrue(reply.contains("• audio"));
        assertTrue(reply.contains("• fotografia"));
        assertTrue(reply.contains("/buscar tag:audio"));
        assertTrue(reply.contains("/buscar tag:audio,fotografia"));
    }

    @Test
    void tagsCommandWithArgumentsSearchesByThoseTags() {
        // Given
        when(pieceSearchService.search(any(), eq(0), eq(5)))
                .thenReturn(new PageResponseDTO<>(List.of(), 0, 5, 0, 0));

        // When
        String reply = botService.handleMessage("/tags fotografia #audio");

        // Then
        ArgumentCaptor<PieceSearchCriteriaDTO> captor =
                ArgumentCaptor.forClass(PieceSearchCriteriaDTO.class);
        verify(pieceSearchService).search(captor.capture(), eq(0), eq(5));
        assertEquals(List.of("fotografia", "audio"), captor.getValue().tags());
        assertTrue(reply.contains("No se encontraron piezas"));
    }

    @Test
    void buscarSupportsHashtagAndPluralTagsShortcuts() {
        // Given
        when(pieceSearchService.search(any(), eq(0), eq(5)))
                .thenReturn(new PageResponseDTO<>(List.of(), 0, 5, 0, 0));

        // When
        botService.handleMessage("/buscar marcha #fotografia tags:audio,prensa");

        // Then
        ArgumentCaptor<PieceSearchCriteriaDTO> captor =
                ArgumentCaptor.forClass(PieceSearchCriteriaDTO.class);
        verify(pieceSearchService).search(captor.capture(), eq(0), eq(5));
        assertEquals("marcha", captor.getValue().name());
        assertEquals(List.of("fotografia", "audio", "prensa"), captor.getValue().tags());
    }

    @Test
    void buscarParsesFiltersAndFormatsResultsWithPaginationHint() {
        // Given
        Instant now = Instant.now();
        TagResponseDTO tagDto = new TagResponseDTO(1L, "fotografia", true, null, now, now);
        DigitizationResponseDTO digDto =
                new DigitizationResponseDTO(
                        10L, "https://example.org/foto.jpg", "Frente", List.of(tagDto), now, now);
        PieceResponseDTO pieceDto =
                new PieceResponseDTO(
                        1L,
                        "Marcha",
                        "Plaza de Mayo",
                        LocalDate.of(1983, 12, 10),
                        List.of(digDto),
                        now,
                        now);
        when(pieceSearchService.search(any(), eq(1), eq(5)))
                .thenReturn(new PageResponseDTO<>(List.of(pieceDto), 1, 5, 12, 3));

        // When
        String reply =
                botService.handleMessage(
                        "/buscar marcha tag:fotografia,audio desde:1980-01-01 hasta:1985-12-31"
                                + " pag:2");

        // Then
        ArgumentCaptor<PieceSearchCriteriaDTO> captor =
                ArgumentCaptor.forClass(PieceSearchCriteriaDTO.class);
        verify(pieceSearchService).search(captor.capture(), eq(1), eq(5));
        assertEquals("marcha", captor.getValue().name());
        assertEquals(List.of("fotografia", "audio"), captor.getValue().tags());
        assertEquals(LocalDate.of(1980, 1, 1), captor.getValue().fromDate());
        assertEquals(LocalDate.of(1985, 12, 31), captor.getValue().toDate());
        assertTrue(reply.contains("#1 Marcha (1983-12-10)"));
        assertTrue(reply.contains("https://example.org/foto.jpg"));
        assertTrue(reply.contains("pag:3"));
    }

    @Test
    void buscarReturnsHelpfulErrorOnInvalidDate() {
        // When
        String reply = botService.handleMessage("/buscar desde:no-es-fecha");

        // Then
        assertTrue(reply.contains("Error en la búsqueda:"));
    }
}
