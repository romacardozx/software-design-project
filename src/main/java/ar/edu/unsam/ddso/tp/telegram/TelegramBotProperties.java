package ar.edu.unsam.ddso.tp.telegram;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "telegram.bot")
public record TelegramBotProperties(
        boolean enabled, String token, String apiBaseUrl, int pageSize) {

    public TelegramBotProperties {
        if (token == null) {
            token = "";
        }
        if (apiBaseUrl == null || apiBaseUrl.isBlank()) {
            apiBaseUrl = "https://api.telegram.org";
        }
        if (pageSize < 1) {
            pageSize = 5;
        }
    }
}
