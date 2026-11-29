package ar.edu.unsam.ddso.tp.telegram;

public record TelegramIncomingMessage(long updateId, long chatId, String text) {}
