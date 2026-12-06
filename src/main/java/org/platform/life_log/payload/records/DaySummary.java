package org.platform.life_log.payload.records;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.enums.MealType;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 10:00
 */
public record DaySummary(
        LocalDate date,
        Map<MealType, Integer> kcalByType,
        MealTotals totals,
        OptionalInt target,
        Goal goal,
        List<MealRow> meals) {
}
