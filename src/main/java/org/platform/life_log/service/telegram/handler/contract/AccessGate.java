package org.platform.life_log.service.telegram.handler.contract;

import org.platform.life_log.payload.telegram.BotContext;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
public interface AccessGate {

    void handleBlocked(BotContext ctx);
}
