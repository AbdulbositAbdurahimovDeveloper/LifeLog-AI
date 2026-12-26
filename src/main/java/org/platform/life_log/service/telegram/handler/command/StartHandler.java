package org.platform.life_log.service.telegram.handler.command;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.auth.TelegramCodeLogin;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.config.properties.AppProp;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 12:30
 */
@Component
@RequiredArgsConstructor
public class StartHandler implements MessageHandler {

    private final TelegramApi api;
    private final Keyboards keyboards;
    private final Msg msg;
    private final TelegramCodeLogin codeLogin;
    private final AppProp appProp;

    @Override
    public boolean supports(BotContext ctx) {
        return ctx.isCommand("start");
    }

    @Override
    public void handle(BotContext ctx) {
        String requestId = ctx.loginRequestId();
        if (requestId != null) {
            sendLoginCode(ctx, requestId);
            return;
        }
        // bitta xabarda inline va reply klaviatura bo'lmaydi: tugmalar alohida xabarda
        api.sendHtml(ctx.chatId(), msg.t("start.welcome"), keyboards.openApp());
        api.sendMessage(ctx.chatId(), msg.t("start.menu"), keyboards.mainMenu(ctx.user()));
    }

    // kod boshqalar ko'radigan chatga yuborilmaydi
    private void sendLoginCode(BotContext ctx, String requestId) {
        if (!ctx.message().getChat().isUserChat()) {
            return;
        }
        long minutes = appProp.getVerification().getCodeTtl().toMinutes();
        codeLogin.issueCode(requestId, ctx.user()).ifPresentOrElse(
                code -> api.sendHtml(ctx.chatId(), msg.t("tglogin.code", code, minutes), keyboards.copyCode(code)),
                () -> api.sendHtml(ctx.chatId(), msg.t("tglogin.expired"), null));
    }
}
