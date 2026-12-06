package org.platform.life_log.service.telegram.handler.command;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.mapper.ReportFormatter;
import org.platform.life_log.service.telegram.mapper.WeekChartRenderer;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 10:30
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WeekHandler implements MessageHandler {

    private final DailySummaryService summaryService;
    private final ReportFormatter formatter;
    private final WeekChartRenderer chartRenderer;
    private final TelegramApi api;

    @Override
    public boolean supports(BotContext ctx) {
        return ctx.isCommand("hafta");
    }

    @Override
    public void handle(BotContext ctx) {
        AppUser u = ctx.user();
        List<DaySummary> days = summaryService.week(u, summaryService.today(u));
        if (days.stream().anyMatch(d -> !d.meals().isEmpty())) {
            try {
                api.sendImage(
                        ctx.chatId(),
                        chartRenderer.render(days),
                        formatter.weekCaption(days),
                        null);
                return;
            } catch (RuntimeException e) {
                // Rasm chizilmasa yoki yuborilmasa, matnli hisobot ketadi
                log.warn("Week chart failed, falling back to text. error={}", e.getClass().getSimpleName());
            }
        }
        api.sendMessage(ctx.chatId(), formatter.week(days), null);
    }
}
