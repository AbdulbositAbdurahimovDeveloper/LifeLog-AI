package org.platform.life_log.service.telegram.util;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 23:15
 *
 * Tugma rangi (Bot API 9.4 "style"): tasdiqlash yashil, o'chirish va rad etish qizil. Yashil tugmasi yo'q ekranda
 * asosiy keyingi qadam ko'k (ekranda bittadan ko'p emas). Qolgan tugmalar odatiy rangda qoladi. Rangni
 * qo'llamaydigan eski ilovada tugma oddiy ko'rinadi.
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

    public static InlineKeyboardButton primary(InlineKeyboardButton button) {
        button.setStyle("primary");
        return button;
    }
}
