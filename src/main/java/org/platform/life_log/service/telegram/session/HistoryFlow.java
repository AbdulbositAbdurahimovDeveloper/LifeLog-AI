package org.platform.life_log.service.telegram.session;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.mapper.DayCardRenderer;
import org.platform.life_log.service.telegram.mapper.HistoryKeyboard;
import org.platform.life_log.service.telegram.mapper.ReportFormatter;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

/**
 * Tarix: har kun rasm karta (xotirada chiziladi) va izoh bilan chiqadi. Oldingi/keyingi kun mantig'i
 * {@link HistoryKeyboard} da; bu yerda faqat xabarni yuborish va almashtirish.
 *
 * Created by: Abdulbosit
 * DateTime: 12/11/26 12:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HistoryFlow {

    private final DailySummaryService summaryService;
    private final ReportFormatter formatter;
    private final DayCardRenderer cardRenderer;
    private final HistoryKeyboard historyKeyboard;
    private final TelegramApi api;

    /** /tarix: bugungi kun yangi xabar bo'lib chiqadi. */
    public void open(AppUser u, long chatId) {
        send(u, chatId, summaryService.today(u));
    }

    /**
     * Oldingi/keyingi: shu xabardagi rasm va izoh almashadi. Eski (matnli) xabarni rasmga aylantirib bo'lmaydi:
     * u o'chirilib, kun yangi xabar bo'lib chiqadi.
     */
    public void show(
            AppUser u,
            long chatId,
            long messageId,
            LocalDate date) {
        LocalDate today = summaryService.today(u);
        DaySummary day = summaryService.day(u, date);
        try {
            api.editImage(
                    chatId,
                    messageId,
                    cardRenderer.render(day, date.equals(today)),
                    formatter.dayCaption(day),
                    historyKeyboard.of(u, day, today));
            return;
        } catch (RuntimeException e) {
            log.warn("History edit failed, sending a new message. error={}", e.getClass().getSimpleName());
        }
        discard(chatId, messageId);
        send(u, chatId, date);
    }

    private void send(AppUser u, long chatId, LocalDate date) {
        LocalDate today = summaryService.today(u);
        DaySummary day = summaryService.day(u, date);
        boolean isToday = date.equals(today);
        InlineKeyboardMarkup keyboard = historyKeyboard.of(u, day, today);
        try {
            api.sendImage(
                    chatId,
                    cardRenderer.render(day, isToday),
                    formatter.dayCaption(day),
                    keyboard);
        } catch (RuntimeException e) {
            // Rasm chizilmasa yoki yuborilmasa, kun baribir matn bo'lib chiqadi (tugmalar bilan)
            log.warn("History card failed, falling back to text. error={}", e.getClass().getSimpleName());
            api.sendMessage(chatId, formatter.day(day, isToday), keyboard);
        }
    }

    private void discard(long chatId, long messageId) {
        try {
            api.deleteMessage(chatId, messageId);
        } catch (RuntimeException e) {
            log.warn("Message delete failed. error={}", e.getClass().getSimpleName());
        }
    }
}
