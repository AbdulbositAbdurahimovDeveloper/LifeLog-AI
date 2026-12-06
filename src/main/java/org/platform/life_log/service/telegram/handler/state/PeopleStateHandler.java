package org.platform.life_log.service.telegram.handler.state;

import java.time.ZoneId;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.StateHandler;
import org.platform.life_log.service.telegram.mapper.PersonCardRenderer;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Noto'g'ri kiritishda holat saqlanadi: admin qayta yozadi.
 *
 * Created by: Abdulbosit
 * DateTime: 12/7/26 00:05
 */
@Component
@RequiredArgsConstructor
public class PeopleStateHandler implements StateHandler {

    private static final int MAX_LIMIT = 1000;

    private final UserService userService;
    private final UserStateService stateService;
    private final PersonCardRenderer renderer;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public Set<UserState> states() {
        return Set.of(UserState.ADMIN_USER_LIMIT);
    }

    @Override
    public void handle(BotContext ctx) {
        AppUser admin = ctx.user();
        if (!ctx.isAdmin()) {
            stateService.clear(admin);
            api.sendMessage(ctx.chatId(), msg.t("admin.forbidden"), null);
            return;
        }
        String text = ctx.text() == null ? "" : ctx.text().trim();
        Integer limit = null;
        if (!"-".equals(text)) {
            if (!text.matches("\\d{1,4}") || Integer.parseInt(text) > MAX_LIMIT) {
                api.sendMessage(ctx.chatId(), msg.t("admin.limit_invalid"), null);
                return;
            }
            limit = Integer.parseInt(text);
        }
        Map<String, Object> payload = stateService.payload(admin);
        stateService.clear(admin);
        long userId = ((Number) payload.get("userId")).longValue();
        userService.setDailyLimit(userId, limit);
        api.sendMessage(ctx.chatId(), msg.t("admin.limit_saved"), null);
        RenderedCard card = renderer.card(userService.get(userId), ZoneId.of(admin.getTimezone()));
        api.editMessageText(
                ctx.chatId(),
                ((Number) payload.get("msgId")).longValue(),
                card.text(),
                card.keyboard());
    }
}
