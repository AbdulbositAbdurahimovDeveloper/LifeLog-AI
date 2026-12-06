package org.platform.life_log.service.telegram.handler.command;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.mapper.DayCardRenderer;
import org.platform.life_log.service.telegram.mapper.ReportFormatter;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 10:30
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TodayHandler implements MessageHandler {

    private final DailySummaryService summaryService;
    private final ReportFormatter formatter;
    private final DayCardRenderer cardRenderer;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public boolean supports(BotContext ctx) {
        return ctx.isCommand("bugun") || msg.t("menu.today").equals(ctx.text());
    }

    @Override
    public void handle(BotContext ctx) {
        AppUser u = ctx.user();
        LocalDate today = summaryService.today(u);
        DaySummary summary = summaryService.day(u, today);
        // Ovqat bo'lmasa oddiy xabar yetarli; rasm faqat ko'rsatadigan narsa bor bo'lganda
        if (!summary.meals().isEmpty()) {
            try {
                api.sendImage(
                        ctx.chatId(),
                        cardRenderer.render(summary, true),
                        formatter.dayCaption(summary),
                        null);
                return;
            } catch (RuntimeException e) {
                // Rasm chizilmasa (shrift yo'q muhit) yoki yuborilmasa, foydalanuvchi baribir matnli hisobotni oladi
                log.warn("Day card failed, falling back to text. error={}", e.getClass().getSimpleName());
            }
        }
        api.sendMessage(ctx.chatId(), formatter.day(summary, true), null);
    }
}
