package org.platform.life_log.service.telegram.handler.command;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/26/26 18:30
 */
@Component
@RequiredArgsConstructor
public class MobileHandler implements MessageHandler {

    private final TelegramApi api;
    private final Keyboards keyboards;
    private final Msg msg;

    @Override
    public boolean supports(BotContext ctx) {
        return msg.t("menu.mobile").equals(ctx.text());
    }

    @Override
    public void handle(BotContext ctx) {
        api.sendMessage(ctx.chatId(), msg.t("mobile.choose"), keyboards.mobilePlatforms());
    }
}
