package org.platform.life_log.payload.ai.food;

import java.math.BigDecimal;
import org.platform.life_log.enums.GramsSource;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
public record FoodItemEstimate(
        String name,
        String canonicalName,
        BigDecimal grams,
        GramsSource gramsSource,
        Per100g per100g,
        int identificationConfidence,
        int portionConfidence) {
}
