package org.platform.life_log.payload.telegram;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:59
 */
public record RenderedCard(String text, InlineKeyboardMarkup keyboard) {
}
