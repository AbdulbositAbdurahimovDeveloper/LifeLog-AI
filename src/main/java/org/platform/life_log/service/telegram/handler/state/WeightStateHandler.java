package org.platform.life_log.service.telegram.handler.state;

import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.handler.contract.StateHandler;
import org.platform.life_log.service.telegram.session.WeightFlow;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:30
 */
@Component
@RequiredArgsConstructor
public class WeightStateHandler implements StateHandler {

    private final WeightFlow flow;
    private final UserStateService stateService;

    @Override
    public Set<UserState> states() {
        return Set.of(UserState.WEIGHT_INPUT);
    }

    @Override
    public void handle(BotContext ctx) {
        if (flow.submit(ctx, ctx.text())) {
            stateService.clear(ctx.user());
        }
    }
}
