package org.platform.life_log.service.telegram.handler.callback;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.exception.TelegramCallException;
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
@Slf4j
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
        AppUser target = null;
        String result;
        if (APPROVE.equals(data.arg(0))) {
            target = userService.approve(userId, admin);
            result = msg.t("access.approved_by", adminName);
        } else {
            userService.reject(userId, admin);
            result = msg.t("access.rejected_by", adminName);
        }
        api.editMessageText(ctx.chatId(), ctx.callback().getMessage().getMessageId(), result, null);
        if (target != null) {
            grant(target);
        }
        return null;
    }

    // Qaror saqlangan: foydalanuvchi botni bloklagan bo'lsa ham admin kartasi yangilanib bo'lgan
    private void grant(AppUser target) {
        try {
            api.sendMessage(target.getTelegramId(), msg.t("access.granted"), keyboards.mainMenu(target));
        } catch (TelegramCallException e) {
            log.warn("Access grant message failed. userId={}", target.getId(), e);
        }
    }
}
