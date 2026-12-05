package org.platform.life_log.service.telegram.handler.callback;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 12:30
 */
@Component
@RequiredArgsConstructor
public class AccessCallbackHandler implements CallbackHandler {

    public static final String PREFIX = "aa";
    public static final String APPROVE = "y";
    public static final String REJECT = "n";

    private final UserService userService;
    private final TelegramApi api;
    private final Keyboards keyboards;
    private final Msg msg;

    @Override
    public String prefix() {
        return PREFIX;
    }

    @Override
    public String handle(BotContext ctx, CallbackData data) {
        if (!ctx.isAdmin()) {
            return null;
        }
        long userId = data.longArg(1);
        if (userService.get(userId).getAccessDecidedAt() != null) {
            return msg.t("access.already_decided");
        }
        AppUser admin = ctx.user();
        String adminName = admin.getFirstName();
        String result;
        if (APPROVE.equals(data.arg(0))) {
            AppUser target = userService.approve(userId, admin);
            api.sendMessage(target.getTelegramId(), msg.t("access.granted"), keyboards.mainMenu(target));
            result = msg.t("access.approved_by", adminName);
        } else {
            userService.reject(userId, admin);
            result = msg.t("access.rejected_by", adminName);
        }
        api.editMessageText(ctx.chatId(), ctx.callback().getMessage().getMessageId(), result, null);
        return null;
    }
}
