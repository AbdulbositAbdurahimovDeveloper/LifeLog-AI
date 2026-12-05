package org.platform.life_log.service.telegram.handler.contract;

import org.platform.life_log.payload.telegram.BotContext;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
public interface MessageHandler {

    boolean supports(BotContext ctx);

    void handle(BotContext ctx);

    /** Mos kelganlar ichidan eng kichigi tanlanadi. */
    default int order() {
        return 100;
    }
}
