package org.platform.life_log.exception;

import org.platform.life_log.enums.MealStatus;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:30
 */
public class MealNotActiveException extends RuntimeException {

    public MealNotActiveException(long mealId, MealStatus status) {
        super("Meal " + mealId + " is " + status);
    }
}
