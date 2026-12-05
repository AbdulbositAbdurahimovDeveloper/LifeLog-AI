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
