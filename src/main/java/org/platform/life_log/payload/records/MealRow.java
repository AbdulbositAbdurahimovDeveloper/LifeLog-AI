package org.platform.life_log.payload.records;

import org.platform.life_log.enums.MealType;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 10:00
 */
public record MealRow(long mealId, MealType type, String title, int kcal) {
}
