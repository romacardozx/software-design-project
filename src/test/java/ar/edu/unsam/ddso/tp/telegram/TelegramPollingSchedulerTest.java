package ar.edu.unsam.ddso.tp.telegram;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

@ExtendWith(MockitoExtension.class)
class TelegramPollingSchedulerTest {

    @Mock private TelegramGateway gateway;
    @Mock private TelegramBotService botService;

    private TelegramPollingScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new TelegramPollingScheduler(gateway, botService);
    }

    @Test
    void onApplicationReadyRegistersBotCommands() {
        // When
        scheduler.onApplicationReady();

        // Then
        verify(gateway).registerCommands();
    }

    @Test
    void pollOnceIsolatesUnexpectedErrorsAndContinuesWithNextMessages() {
        // Given
        TelegramIncomingMessage failing = new TelegramIncomingMessage(10L, 100L, "/buscar fail");
        TelegramIncomingMessage ok = new TelegramIncomingMessage(11L, 200L, "/help");
        when(gateway.fetchUpdates(0L)).thenReturn(List.of(failing, ok));
        when(botService.handleMessage("/buscar fail"))
                .thenThrow(new RuntimeException("DB unavailable"));
        when(botService.handleMessage("/help")).thenReturn("help text");

        // When
        scheduler.pollOnce();

        // Then
        verify(gateway)
                .sendText(
                        100L,
                        "Ocurrio un error inesperado al procesar tu consulta. Intenta nuevamente.");
        verify(gateway).sendText(200L, "help text");
    }
}
