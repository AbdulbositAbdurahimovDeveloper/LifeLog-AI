package org.platform.life_log.service.telegram.api;

import java.util.List;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 16:25
 */
public interface TelegramApi {

    /** markup bo'sh bo'lishi mumkin; message_id qaytaradi. */
    long sendMessage(long chatId, String text, ReplyKeyboard markup);

    /** Xabarni Telegram HTML bilan yuboradi (tashqi matn chaqiruvchida escape qilingan); message_id qaytaradi. */
    long sendHtml(long chatId, String html, ReplyKeyboard markup);

    void editMessageText(long chatId, long messageId, String text, InlineKeyboardMarkup markup);

    /** Matnli xabarni Telegram HTML bilan tahrirlaydi (tashqi matn chaqiruvchida escape qilingan). */
    void editHtml(long chatId, long messageId, String html, InlineKeyboardMarkup markup);

    /** Matn yoki izohga tegmay faqat tugmalarni almashtiradi (rasmli xabarda ham ishlaydi). */
    void editMessageReplyMarkup(long chatId, long messageId, InlineKeyboardMarkup markup);

    void deleteMessage(long chatId, long messageId);

    void answerCallbackQuery(String callbackQueryId, String text);

    long sendPhoto(long chatId, String fileId, String caption, InlineKeyboardMarkup markup);

    /** Xotiradagi PNG'ni rasm qilib yuboradi (diskka yozilmaydi); izoh Telegram HTML; message_id qaytaradi. */
    long sendImage(
            long chatId,
            byte[] png,
            String caption,
            InlineKeyboardMarkup markup);

    /**
     * Rasmli xabardagi rasm va izohni almashtiradi (tarixda kundan kunga o'tish). Matnli xabarda Telegram xato
     * qaytaradi: chaqiruvchi yangi xabar yuboradi.
     */
    void editImage(
            long chatId,
            long messageId,
            byte[] png,
            String caption,
            InlineKeyboardMarkup markup);

    /** Rasmli xabarda rasmga tegmay faqat izoh (Telegram HTML) va tugmalarni almashtiradi. */
    void editCaption(
            long chatId,
            long messageId,
            String caption,
            InlineKeyboardMarkup markup);

    /** Telegram'da turgan faylni file_id bilan yuboradi; izoh Telegram HTML. */
    void sendDocument(long chatId, String fileId, String caption);

    /** Faylni Telegram'ga yuklab yuboradi; keyingi yuborishlar uchun file_id qaytaradi. */
    String uploadDocument(long chatId, byte[] content, String fileName, String caption);

    byte[] downloadFile(String fileId);

    /** Botning username'i (@ belgisisiz). */
    String botUsername();

    void setWebhook(String url, String secretToken, List<String> allowedUpdates);
}
