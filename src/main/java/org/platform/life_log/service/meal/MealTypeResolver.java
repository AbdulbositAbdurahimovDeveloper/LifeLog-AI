package org.platform.life_log.service.meal;

import java.time.LocalTime;
import org.platform.life_log.enums.MealType;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:00
 */
public final class MealTypeResolver {

    private MealTypeResolver() {
    }

    public static MealType resolve(LocalTime localTime) {
        int hour = localTime.getHour();
        if (hour >= 5 && hour < 11) {
            return MealType.BREAKFAST;
        }
        if (hour >= 11 && hour < 16) {
            return MealType.LUNCH;
        }
        if (hour >= 16 && hour < 22) {
            return MealType.DINNER;
        }
        return MealType.SNACK;
    }
}
