package ar.edu.unsam.ddso.tp.telegram;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "telegram.bot.enabled", havingValue = "true")
public class TelegramPollingScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(TelegramPollingScheduler.class);
    private static final String UNEXPECTED_ERROR_REPLY =
            "Ocurrio un error inesperado al procesar tu consulta. Intenta nuevamente.";

    private final TelegramGateway gateway;
    private final TelegramBotService botService;
    private final AtomicLong nextOffset = new AtomicLong(0L);

    public TelegramPollingScheduler(TelegramGateway gateway, TelegramBotService botService) {
        this.gateway = gateway;
        this.botService = botService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        LOGGER.info("Telegram bot polling active");
        gateway.registerCommands();
    }

    @Scheduled(fixedDelayString = "${telegram.bot.poll-interval-ms:2000}")
    public void pollOnce() {
        List<TelegramIncomingMessage> updates = gateway.fetchUpdates(nextOffset.get());
        for (TelegramIncomingMessage msg : updates) {
            nextOffset.set(msg.updateId() + 1);
            String reply = handleSafely(msg);
            gateway.sendText(msg.chatId(), reply);
        }
    }

    private String handleSafely(TelegramIncomingMessage msg) {
        try {
            return botService.handleMessage(msg.text());
        } catch (RuntimeException ex) {
            LOGGER.error(
                    "Unexpected error handling Telegram message from chat {}", msg.chatId(), ex);
            return UNEXPECTED_ERROR_REPLY;
        }
    }
}
