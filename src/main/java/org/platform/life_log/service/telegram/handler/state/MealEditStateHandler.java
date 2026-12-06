package org.platform.life_log.service.telegram.handler.state;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.MealEditService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.StateHandler;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 16:10
 */
@Component
@RequiredArgsConstructor
public class MealEditStateHandler implements StateHandler {

    private final MealEditService editService;
    private final TelegramApi api;

    @Override
    public Set<UserState> states() {
        return Set.of(
                UserState.MEAL_EDIT_GRAMS,
                UserState.MEAL_EDIT_NAME,
                UserState.MEAL_ADD_ITEM);
    }

    @Override
    public void handle(BotContext ctx) {
        String reply = editService.typed(ctx.user(), ctx.chatId(), ctx.text());
        if (reply != null) {
            api.sendMessage(ctx.chatId(), reply, null);
        }
    }
}
