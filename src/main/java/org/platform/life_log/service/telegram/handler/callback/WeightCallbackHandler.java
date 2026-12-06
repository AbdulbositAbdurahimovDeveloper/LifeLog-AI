package org.platform.life_log.service.telegram.handler.callback;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.session.WeightFlow;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/10/26 18:10
 *
 * "Yangi vazn kiritish" tugmasi: shundan keyingina vazn so'raladi.
 */
@Component
@RequiredArgsConstructor
public class WeightCallbackHandler implements CallbackHandler {

    private static final String PREFIX = "w";
    private static final String NEW = "n";

    private final WeightFlow weightFlow;

    @Override
    public String prefix() {
        return PREFIX;
    }

    @Override
    public String handle(BotContext ctx, CallbackData data) {
        if (NEW.equals(data.arg(0))) {
            weightFlow.askInput(ctx);
        }
        return null;
    }
}
