package org.platform.life_log.service.telegram.handler.command;

import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.payload.telegram.MessageRef;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.service.telegram.mapper.PersonCardRenderer;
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
    private final UserService userService;
    private final PersonCardRenderer renderer;
    private final Keyboards keyboards;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public boolean supports(BotContext ctx) {
        String text = ctx.text();
        return msg.t("menu.admin").equals(text)
                || msg.t("admin.menu.back").equals(text)
                || msg.t("admin.menu.provider").equals(text)
                || msg.t("admin.menu.model").equals(text)
                || msg.t("admin.menu.people").equals(text);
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
            flow.providers(ctx.chatId(), MessageRef.NONE);
        } else if (msg.t("admin.menu.people").equals(text)) {
            RenderedCard card = renderer.list(
                    userService.list(0, PersonCardRenderer.PAGE_SIZE),
                    ZoneId.of(ctx.user().getTimezone()));
            api.sendMessage(ctx.chatId(), card.text(), card.keyboard());
        } else {
            flow.status(ctx.user(), ctx.chatId(), MessageRef.NONE);
        }
    }
}
