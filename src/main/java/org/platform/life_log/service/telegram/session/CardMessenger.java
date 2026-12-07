package org.platform.life_log.service.telegram.session;

import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.payload.telegram.MessageRef;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 01:30
 *
 * Rasmli admin kartalari: tugma bosilgan xabar shu karta bilan tahrirlanadi, bo'lmasa yangi xabar yuboriladi.
 * Rasmli xabarni matnga, matnli xabarni rasmga aylantirib bo'lmaydi: bunda eski xabar o'chirilib, yangisi
 * yuboriladi.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CardMessenger {

    private final TelegramApi api;

    /** caption Telegram HTML. Rasm chizilmasa (shrift yo'q muhit) izoh oddiy matn bo'lib chiqadi. */
    public void image(
            long chatId,
            MessageRef at,
            Supplier<byte[]> card,
            String caption,
            InlineKeyboardMarkup markup) {
        byte[] png;
        try {
            png = card.get();
        } catch (RuntimeException e) {
            log.warn("Card render failed, falling back to text. error={}", e.getClass().getSimpleName());
            text(
                    chatId,
                    at,
                    plainText(caption),
                    markup);
            return;
        }
        if (at.messageId() != null && at.photo()) {
            api.editImage(
                    chatId,
                    at.messageId(),
                    png,
                    caption,
                    markup);
            return;
        }
        discard(chatId, at.messageId());
        api.sendImage(
                chatId,
                png,
                caption,
                markup);
    }

    /** Rasm joyida qoladi, faqat izoh va tugmalar; rasmli xabar bo'lmasa to'liq karta ko'rsatiladi. */
    public void caption(
            long chatId,
            MessageRef at,
            Supplier<byte[]> card,
            String caption,
            InlineKeyboardMarkup markup) {
        if (at.messageId() != null && at.photo()) {
            api.editCaption(
                    chatId,
                    at.messageId(),
                    caption,
                    markup);
            return;
        }
        image(
                chatId,
                at,
                card,
                caption,
                markup);
    }

    /** Oddiy matn (parse mode'siz). */
    public void text(
            long chatId,
            MessageRef at,
            String text,
            InlineKeyboardMarkup markup) {
        if (at.messageId() != null && !at.photo()) {
            api.editMessageText(
                    chatId,
                    at.messageId(),
                    text,
                    markup);
            return;
        }
        discard(chatId, at.messageId());
        api.sendMessage(chatId, text, markup);
    }

    private static String plainText(String caption) {
        return caption.replaceAll("<[^>]+>", "")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&amp;", "&");
    }

    private void discard(long chatId, Long messageId) {
        if (messageId == null) {
            return;
        }
        try {
            api.deleteMessage(chatId, messageId);
        } catch (RuntimeException e) {
            log.warn("Message delete failed. error={}", e.getClass().getSimpleName());
        }
    }
}
