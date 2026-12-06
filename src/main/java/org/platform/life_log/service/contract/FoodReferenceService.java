package org.platform.life_log.service.contract;

import org.platform.life_log.payload.ai.food.FoodItemEstimate;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:30
 */
public interface FoodReferenceService {

    Long recordAiEstimate(FoodItemEstimate e, String model, boolean fromLabel);

    void recordUserCorrection(String canonicalName);
}
