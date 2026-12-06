package org.platform.life_log.exception;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:30
 */
public class MealNotFoundException extends RuntimeException {

    public MealNotFoundException(long mealId) {
        super("Meal not found: " + mealId);
    }
}
