package ar.edu.unsam.ddso.tp.telegram;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "telegram.bot.enabled", havingValue = "true")
public class TelegramPollingScheduler {

    private final TelegramGateway gateway;
    private final TelegramBotService botService;
    private final AtomicLong nextOffset = new AtomicLong(0L);

    public TelegramPollingScheduler(TelegramGateway gateway, TelegramBotService botService) {
        this.gateway = gateway;
        this.botService = botService;
    }

    @Scheduled(fixedDelayString = "${telegram.bot.poll-interval-ms:2000}")
    public void pollOnce() {
        List<TelegramIncomingMessage> updates = gateway.fetchUpdates(nextOffset.get());
        for (TelegramIncomingMessage msg : updates) {
            nextOffset.set(msg.updateId() + 1);
            String reply = botService.handleMessage(msg.text());
            gateway.sendText(msg.chatId(), reply);
        }
    }
}
