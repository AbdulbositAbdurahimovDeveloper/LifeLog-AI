package org.platform.life_log.service.telegram.handler.command;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.mapper.HistoryKeyboard;
import org.platform.life_log.service.telegram.mapper.ReportFormatter;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 10:30
 */
@Component
@RequiredArgsConstructor
public class HistoryHandler implements MessageHandler {

    private final DailySummaryService summaryService;
    private final ReportFormatter formatter;
    private final HistoryKeyboard historyKeyboard;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public boolean supports(BotContext ctx) {
        return ctx.isCommand("tarix") || msg.t("menu.history").equals(ctx.text());
    }

    @Override
    public void handle(BotContext ctx) {
        AppUser u = ctx.user();
        LocalDate today = summaryService.today(u);
        DaySummary day = summaryService.day(u, today);
        api.sendMessage(ctx.chatId(), formatter.day(day, true), historyKeyboard.of(u, day, today));
    }
}
