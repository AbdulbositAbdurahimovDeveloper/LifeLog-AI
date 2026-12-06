package org.platform.life_log.service.telegram.handler.state;

import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.MealAnswerService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.StateHandler;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 14:30
 */
@Component
@RequiredArgsConstructor
public class MealAnswerStateHandler implements StateHandler {

    private final MealAnswerService answerService;
    private final UserStateService userStateService;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public Set<UserState> states() {
        return Set.of(UserState.MEAL_ANSWER);
    }

    @Override
    public void handle(BotContext ctx) {
        AppUser u = ctx.user();
        Map<String, Object> payload = userStateService.payload(u);
        String reply;
        if (payload.get("mealId") instanceof Number mealId && payload.get("q") instanceof Number q) {
            reply = answerService.typed(
                    u,
                    ctx.chatId(),
                    mealId.longValue(),
                    q.intValue(),
                    ctx.text());
        } else {
            userStateService.clear(u);
            reply = msg.t("meal.stale");
        }
        if (reply != null) {
            api.sendMessage(ctx.chatId(), reply, null);
        }
    }
}
