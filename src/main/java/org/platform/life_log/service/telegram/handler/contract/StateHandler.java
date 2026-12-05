package org.platform.life_log.service.telegram.handler.contract;

import java.util.Set;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.telegram.BotContext;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
public interface StateHandler {

    Set<UserState> states();

    void handle(BotContext ctx);
}
