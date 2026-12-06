package org.platform.life_log.payload.ai.food;

import java.math.BigDecimal;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
public record Per100g(BigDecimal kcal, BigDecimal protein, BigDecimal fat, BigDecimal carbs) {
}
