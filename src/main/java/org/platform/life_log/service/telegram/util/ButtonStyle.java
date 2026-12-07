package org.platform.life_log.service.telegram.util;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 23:15
 *
 * Tugma rangi (Bot API 9.4 "style"): faqat tasdiqlash yashil, o'chirish va rad etish qizil; qolgan tugmalar
 * odatiy rangda qoladi. Rangni qo'llamaydigan eski ilovada tugma oddiy ko'rinadi.
 */
public final class ButtonStyle {

    private ButtonStyle() {
    }

    public static InlineKeyboardButton success(InlineKeyboardButton button) {
        button.setStyle("success");
        return button;
    }

    public static InlineKeyboardButton danger(InlineKeyboardButton button) {
        button.setStyle("danger");
        return button;
    }
}
