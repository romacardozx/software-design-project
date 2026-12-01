package ar.edu.unsam.ddso.tp.telegram;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "telegram.bot.enabled", havingValue = "true")
public final class TelegramRestGateway implements TelegramGateway {

    private static final Logger LOGGER = LoggerFactory.getLogger(TelegramRestGateway.class);
    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final int MAX_MESSAGE_LENGTH = 4096;
    private static final String TRUNCATED_SUFFIX = "\n\n... (mensaje truncado)";
    private static final List<Map<String, String>> BOT_COMMANDS =
            List.of(
                    Map.of(
                            "command",
                            "buscar",
                            "description",
                            "Buscar piezas (texto, #tag, fechas)"),
                    Map.of("command", "tags", "description", "Ver tags activos o buscar por tag"),
                    Map.of("command", "help", "description", "Ver ayuda y ejemplos de uso"));

    private final RestClient restClient;

    public TelegramRestGateway(TelegramBotProperties properties) {
        if (properties.token().isBlank()) {
            throw new IllegalStateException(
                    "telegram.bot.token must be configured when telegram.bot.enabled=true");
        }
        String baseUrl = properties.apiBaseUrl() + "/bot" + properties.token();
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        LOGGER.info("Telegram REST gateway configured (apiBaseUrl={})", properties.apiBaseUrl());
    }

    @Override
    public List<TelegramIncomingMessage> fetchUpdates(long offset) {
        try {
            Map<String, Object> body =
                    restClient
                            .get()
                            .uri(
                                    uriBuilder ->
                                            uriBuilder
                                                    .path("/getUpdates")
                                                    .queryParam("offset", offset)
                                                    .queryParam("timeout", 0)
                                                    .build())
                            .retrieve()
                            .body(MAP_TYPE);
            return extractMessages(body);
        } catch (RestClientException ex) {
            LOGGER.warn("Failed to poll Telegram updates: {}", ex.getMessage());
            return List.of();
        }
    }

    @Override
    public void sendText(long chatId, String text) {
        String safeText = truncateMessage(text);
        try {
            restClient
                    .post()
                    .uri("/sendMessage")
                    .body(Map.of("chat_id", chatId, "text", safeText))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            LOGGER.warn("Failed to send Telegram reply to chat {}: {}", chatId, ex.getMessage());
        }
    }

    @Override
    public void registerCommands() {
        try {
            restClient
                    .post()
                    .uri("/setMyCommands")
                    .body(Map.of("commands", BOT_COMMANDS))
                    .retrieve()
                    .toBodilessEntity();
            LOGGER.info("Registered Telegram bot commands menu");
        } catch (RestClientException ex) {
            LOGGER.warn("Failed to register Telegram bot commands: {}", ex.getMessage());
        }
    }

    private String truncateMessage(String text) {
        if (text.length() <= MAX_MESSAGE_LENGTH) {
            return text;
        }
        return text.substring(0, MAX_MESSAGE_LENGTH - TRUNCATED_SUFFIX.length()) + TRUNCATED_SUFFIX;
    }

    private List<TelegramIncomingMessage> extractMessages(@Nullable Map<String, Object> body) {
        if (body == null || !(body.get("result") instanceof List<?> updates)) {
            return List.of();
        }
        List<TelegramIncomingMessage> messages = new ArrayList<>();
        for (Object item : updates) {
            TelegramIncomingMessage parsed = parseUpdate(item);
            if (parsed != null) {
                messages.add(parsed);
            }
        }
        return messages;
    }

    private @Nullable TelegramIncomingMessage parseUpdate(@Nullable Object item) {
        if (!(item instanceof Map<?, ?> updateMap)) {
            return null;
        }
        Long updateId = toLong(updateMap.get("update_id"));
        if (updateId == null || !(updateMap.get("message") instanceof Map<?, ?> msgMap)) {
            return null;
        }
        if (!(msgMap.get("chat") instanceof Map<?, ?> chatMap)) {
            return null;
        }
        Long chatId = toLong(chatMap.get("id"));
        Object rawText = msgMap.get("text");
        if (chatId == null || !(rawText instanceof String text)) {
            return null;
        }
        return new TelegramIncomingMessage(updateId, chatId, text);
    }

    private @Nullable Long toLong(@Nullable Object value) {
        return value instanceof Number number ? number.longValue() : null;
    }
}
