package org.platform.life_log.service.telegram.handler.command;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 12:30
 */
@Component
@RequiredArgsConstructor
public class HelpHandler implements MessageHandler {

    private final TelegramApi api;
    private final Msg msg;

    @Override
    public boolean supports(BotContext ctx) {
        return ctx.isCommand("yordam") || ctx.isCommand("help");
    }

    @Override
    public void handle(BotContext ctx) {
        api.sendMessage(ctx.chatId(), msg.t("help.text"), null);
    }
}
