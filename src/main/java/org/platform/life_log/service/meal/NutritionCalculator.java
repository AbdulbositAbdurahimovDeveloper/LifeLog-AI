package org.platform.life_log.service.meal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.function.Function;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.payload.records.MealTotals;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:00
 */
public final class NutritionCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private NutritionCalculator() {
    }

    // per100 * grams / 100, yaxlitlanmaydi (100 ga bo'lish har doim tugaydi)
    public static BigDecimal amount(BigDecimal per100, BigDecimal grams) {
        return per100.multiply(grams).divide(HUNDRED);
    }

    // Yig'indi yaxlitlanmagan qiymatlardan olinadi, butunga faqat oxirida
    public static MealTotals totals(List<MealItem> items) {
        return new MealTotals(
                sum(items, MealItem::getKcalPer100),
                sum(items, MealItem::getProteinPer100),
                sum(items, MealItem::getFatPer100),
                sum(items, MealItem::getCarbsPer100));
    }

    public static int itemKcal(MealItem item) {
        return round(amount(item.getKcalPer100(), item.getGrams()));
    }

    public static int confidence(int identification, int portion) {
        return (int) Math.round(identification * portion / 100.0);
    }

    private static int sum(List<MealItem> items, Function<MealItem, BigDecimal> per100) {
        BigDecimal total = items.stream()
                .map(item -> amount(per100.apply(item), item.getGrams()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return round(total);
    }

    private static int round(BigDecimal value) {
        return value.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }
}
