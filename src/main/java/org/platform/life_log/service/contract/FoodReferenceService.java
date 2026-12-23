package org.platform.life_log.service.contract;

import java.util.List;
import java.util.Map;
import org.platform.life_log.payload.ai.food.FoodItemEstimate;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:30
 */
public interface FoodReferenceService {

    /** Har taomni yozadi yoki sanog'ini oshiradi. Natija: canonicalName -> yozuv id. */
    Map<String, Long> recordAiEstimates(List<FoodItemEstimate> estimates, String model, boolean fromLabel);

    void recordUserCorrection(String canonicalName);
}
