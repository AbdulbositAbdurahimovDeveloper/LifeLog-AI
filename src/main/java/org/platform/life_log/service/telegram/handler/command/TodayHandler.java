package org.platform.life_log.service.telegram.handler.command;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.exception.TelegramCallException;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.mapper.DayWidgetRenderer;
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
    private final DayWidgetRenderer widgetRenderer;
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
        // Ovqat bo'lmasa oddiy xabar yetarli; widget faqat ko'rsatadigan narsa bor bo'lganda
        if (!summary.meals().isEmpty()) {
            try {
                api.sendWidget(ctx.chatId(), widgetRenderer.render(summary, true), msg.t("report.today_title"));
                return;
            } catch (TelegramCallException | IllegalStateException e) {
                // Widget ishlamasa (eski klient, cheklov) foydalanuvchi baribir hisobotni oladi
                log.warn("Widget failed, falling back to text. error={}", e.getMessage());
            }
        }
        api.sendMessage(ctx.chatId(), formatter.day(summary, true), null);
    }
}
