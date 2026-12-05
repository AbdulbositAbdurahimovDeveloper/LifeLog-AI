package org.platform.life_log.service.telegram.handler.contract;

import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.telegram.util.CallbackData;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
public interface CallbackHandler {

    String prefix();

    /** Toast matnini qaytaradi (bo'lmasa null). */
    String handle(BotContext ctx, CallbackData data);
}
