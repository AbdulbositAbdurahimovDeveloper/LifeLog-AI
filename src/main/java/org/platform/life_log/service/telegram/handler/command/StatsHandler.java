package org.platform.life_log.service.telegram.handler.command;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.records.UsageSummary;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.payload.telegram.MessageRef;
import org.platform.life_log.service.contract.StatsService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.mapper.StatsFormatter;
import org.platform.life_log.service.telegram.mapper.StatsImageRenderer;
import org.platform.life_log.service.telegram.session.CardMessenger;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:10
 */
@Component
@RequiredArgsConstructor
public class StatsHandler implements MessageHandler {

    private static final LocalDate EPOCH = LocalDate.of(2000, 1, 1);
    private static final int TOP_USERS = 20;

    private final StatsService statsService;
    private final StatsFormatter formatter;
    private final StatsImageRenderer images;
    private final CardMessenger messenger;
    private final TelegramApi api;
    private final Msg msg;
    private final Clock clock;

    @Override
    public boolean supports(BotContext ctx) {
        return msg.t("admin.menu.stats").equals(ctx.text());
    }

    @Override
    public void handle(BotContext ctx) {
        if (!ctx.isAdmin()) {
            api.sendMessage(ctx.chatId(), msg.t("admin.forbidden"), null);
            return;
        }
        ZoneId zone = ZoneId.of(ctx.user().getTimezone());
        LocalDate today = LocalDate.now(clock.withZone(zone));
        LocalDate monthStart = today.withDayOfMonth(1);
        UsageSummary day = statsService.overall(today, today, zone);
        UsageSummary month = statsService.overall(monthStart, today, zone);
        UsageSummary total = statsService.overall(EPOCH, today, zone);
        String caption = formatter.format(
                day,
                month,
                total,
                statsService.topUsers(monthStart, today, zone, TOP_USERS),
                statsService.perModel(monthStart, today, zone));
        messenger.image(
                ctx.chatId(),
                MessageRef.NONE,
                () -> images.render(today, day, month, total),
                caption,
                null);
    }
}
