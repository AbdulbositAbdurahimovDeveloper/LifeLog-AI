package org.platform.life_log.service.telegram.handler.command;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.service.telegram.session.ModelAdminFlow;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:40
 */
@Component
@RequiredArgsConstructor
public class AdminMenuHandler implements MessageHandler {

    private final ModelAdminFlow flow;
    private final Keyboards keyboards;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public boolean supports(BotContext ctx) {
        String text = ctx.text();
        return msg.t("menu.admin").equals(text)
                || msg.t("admin.menu.back").equals(text)
                || msg.t("admin.menu.provider").equals(text)
                || msg.t("admin.menu.model").equals(text);
    }

    @Override
    public void handle(BotContext ctx) {
        if (!ctx.isAdmin()) {
            api.sendMessage(ctx.chatId(), msg.t("admin.forbidden"), null);
            return;
        }
        String text = ctx.text();
        if (msg.t("menu.admin").equals(text)) {
            api.sendMessage(ctx.chatId(), msg.t("admin.menu_title"), keyboards.adminMenu());
        } else if (msg.t("admin.menu.back").equals(text)) {
            api.sendMessage(ctx.chatId(), msg.t("admin.back"), keyboards.mainMenu(ctx.user()));
        } else if (msg.t("admin.menu.provider").equals(text)) {
            flow.providers(ctx.chatId(), null);
        } else {
            flow.status(ctx.user(), ctx.chatId(), null);
        }
    }
}
