package org.platform.life_log.service.telegram.handler.command;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.session.HistoryFlow;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 10:30
 */
@Component
@RequiredArgsConstructor
public class HistoryHandler implements MessageHandler {

    private final HistoryFlow flow;
    private final Msg msg;

    @Override
    public boolean supports(BotContext ctx) {
        return ctx.isCommand("tarix") || msg.t("menu.history").equals(ctx.text());
    }

    @Override
    public void handle(BotContext ctx) {
        flow.open(ctx.user(), ctx.chatId());
    }
}
