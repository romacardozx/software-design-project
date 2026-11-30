package ar.edu.unsam.ddso.tp.telegram;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

class TelegramRestGatewayTest {

    private HttpServer server;
    private AtomicReference<String> lastPath;
    private AtomicReference<String> lastBody;
    private TelegramRestGateway gateway;

    @BeforeEach
    void setUp() throws IOException {
        lastPath = new AtomicReference<>("");
        lastBody = new AtomicReference<>("");
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(
                "/",
                exchange -> {
                    lastPath.set(exchange.getRequestURI().toString());
                    lastBody.set(
                            new String(
                                    exchange.getRequestBody().readAllBytes(),
                                    StandardCharsets.UTF_8));
                    String response =
                            "{\"ok\":true,\"result\":[{\"update_id\":7,\"message\":"
                                    + "{\"chat\":{\"id\":42},\"text\":\"/tags\"}}]}";
                    byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().add("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, bytes.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(bytes);
                    }
                });
        server.start();
        String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
        TelegramBotProperties properties =
                new TelegramBotProperties(true, "  123:ABC  ", baseUrl, 5);
        gateway = new TelegramRestGateway(properties);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void fetchUpdatesTrimsTokenAndParsesIncomingMessages() {
        // When
        List<TelegramIncomingMessage> updates = gateway.fetchUpdates(0L);

        // Then
        assertEquals("/bot123:ABC/getUpdates?offset=0&timeout=0", lastPath.get());
        assertEquals(1, updates.size());
        assertEquals(new TelegramIncomingMessage(7L, 42L, "/tags"), updates.getFirst());
    }

    @Test
    void registerCommandsPostsBotMenuToTelegram() {
        // When
        gateway.registerCommands();

        // Then
        assertEquals("/bot123:ABC/setMyCommands", lastPath.get());
        assertTrue(lastBody.get().contains("\"command\":\"buscar\""));
        assertTrue(lastBody.get().contains("\"command\":\"tags\""));
        assertTrue(lastBody.get().contains("\"command\":\"help\""));
    }

    @Test
    void sendTextTruncatesMessagesExceedingTelegramLimit() {
        // Given
        String oversized = "a".repeat(5000);

        // When
        gateway.sendText(42L, oversized);

        // Then
        assertEquals("/bot123:ABC/sendMessage", lastPath.get());
        assertTrue(lastBody.get().contains("(mensaje truncado)"));
        assertTrue(lastBody.get().length() < 4200);
    }
}
