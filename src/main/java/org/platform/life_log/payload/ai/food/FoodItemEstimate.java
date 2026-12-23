package org.platform.life_log.payload.ai.food;

import java.math.BigDecimal;
import org.platform.life_log.enums.GramsSource;
import org.platform.life_log.enums.MealType;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
// mealType: foydalanuvchi qaysi ovqatda yeganini aytgan bo'lsa ("nonushtaga"...), aks holda null
// position: AI hozirgi ro'yxatdan qaytargan taomning raqami, yangi taomda null
public record FoodItemEstimate(
        String name,
        String canonicalName,
        BigDecimal grams,
        GramsSource gramsSource,
        Per100g per100g,
        int identificationConfidence,
        int portionConfidence,
        MealType mealType,
        Integer position) {
}
