package org.platform.life_log.service.telegram.handler.command;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.mapper.ReportFormatter;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 10:30
 */
@Component
@RequiredArgsConstructor
public class WeekHandler implements MessageHandler {

    private final DailySummaryService summaryService;
    private final ReportFormatter formatter;
    private final TelegramApi api;

    @Override
    public boolean supports(BotContext ctx) {
        return ctx.isCommand("hafta");
    }

    @Override
    public void handle(BotContext ctx) {
        AppUser u = ctx.user();
        api.sendMessage(ctx.chatId(), formatter.week(summaryService.week(u, summaryService.today(u))), null);
    }
}
