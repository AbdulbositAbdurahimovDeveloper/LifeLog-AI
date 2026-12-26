package org.platform.life_log.payload.telegram;

import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
public record BotContext(AppUser user, long chatId, Update update) {

    public Message message() {
        return update.getMessage();
    }

    public CallbackQuery callback() {
        return update.getCallbackQuery();
    }

    public String text() {
        return message() == null ? null : message().getText();
    }

    /** "/start login_&lt;requestId&gt;" (mobil ilovaga kirish havolasi) bo'lsa requestId, aks holda null. */
    public String loginRequestId() {
        if (!isCommand("start")) {
            return null;
        }
        String[] parts = text().split(" ", 2);
        return parts.length == 2 && parts[1].startsWith("login_") ? parts[1].substring("login_".length()) : null;
    }

    public boolean isAdmin() {
        return user.getRole() == Role.ADMIN;
    }

    /** "/start", "/start args" va "/start@AnyBot" uchun true. */
    public boolean isCommand(String cmd) {
        String text = text();
        String head = "/" + cmd;
        if (text == null || !text.startsWith(head)) {
            return false;
        }
        return text.length() == head.length() || text.charAt(head.length()) == ' ' || text.charAt(head.length()) == '@';
    }
}
