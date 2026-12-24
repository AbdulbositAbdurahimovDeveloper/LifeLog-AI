package org.platform.life_log.service.telegram.handler.state;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.AppSettingService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.StateHandler;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 13:00
 */
@Component
@RequiredArgsConstructor
public class FreePoolStateHandler implements StateHandler {

    private final AppSettingService appSettings;
    private final UserStateService stateService;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public Set<UserState> states() {
        return Set.of(UserState.ADMIN_FREE_POOL);
    }

    @Override
    public void handle(BotContext ctx) {
        if (!ctx.isAdmin()) {
            stateService.clear(ctx.user());
            api.sendMessage(ctx.chatId(), msg.t("admin.forbidden"), null);
            return;
        }
        String text = ctx.text() == null ? "" : ctx.text().trim();
        if (!text.matches("\\d{1,10}")) {
            api.sendMessage(ctx.chatId(), msg.t("admin.pool_invalid"), null);
            return;
        }
        appSettings.setFreePoolDailyTokens(Long.parseLong(text), ctx.user());
        stateService.clear(ctx.user());
        api.sendMessage(ctx.chatId(), msg.t("admin.pool_saved"), null);
    }
}
