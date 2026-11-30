package ar.edu.unsam.ddso.tp.telegram;

import java.util.List;

public interface TelegramGateway {

    List<TelegramIncomingMessage> fetchUpdates(long offset);

    void sendText(long chatId, String text);

    default void registerCommands() {}
}
