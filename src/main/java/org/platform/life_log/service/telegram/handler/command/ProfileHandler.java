package org.platform.life_log.service.telegram.handler.command;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.session.ProfileFlow;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/8/26 11:50
 */
@Component
@RequiredArgsConstructor
public class ProfileHandler implements MessageHandler {

    private final ProfileFlow flow;
    private final Msg msg;

    @Override
    public boolean supports(BotContext ctx) {
        return ctx.isCommand("profil") || msg.t("menu.profile").equals(ctx.text());
    }

    @Override
    public void handle(BotContext ctx) {
        flow.showProfile(ctx.user(), ctx.chatId(), null);
    }
}
