package ar.edu.unsam.ddso.tp.telegram;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "telegram.bot")
public record TelegramBotProperties(
        boolean enabled, String token, String apiBaseUrl, int pageSize) {

    public TelegramBotProperties {
        token = token == null ? "" : token.trim();
        if (apiBaseUrl == null || apiBaseUrl.isBlank()) {
            apiBaseUrl = "https://api.telegram.org";
        } else {
            apiBaseUrl = apiBaseUrl.trim();
        }
        if (pageSize < 1) {
            pageSize = 5;
        }
    }
}
