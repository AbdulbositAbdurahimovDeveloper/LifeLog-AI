package org.platform.life_log.payload.records;

import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiPurpose;
import org.platform.life_log.payload.ai.AiCompletion;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
// completion: chaqiruv xato bilan tugasa null
public record UsageRecord(
        AppUser user,
        ModelSelection model,
        AiPurpose purpose,
        AiCompletion completion,
        boolean success,
        String errorCode,
        Long mealId) {
}
