package org.platform.life_log.service.meal;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.payload.records.MealTotals;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:00
 */
class NutritionCalculatorTest {

    @Test
    void kcal_300gAt160_is480() {
        MealItem item = item("160", "300");

        assertThat(NutritionCalculator.itemKcal(item)).isEqualTo(480);
    }

    @Test
    void amount_isNotRounded() {
        assertThat(NutritionCalculator.amount(new BigDecimal("111.50"), new BigDecimal("30")))
                .isEqualByComparingTo("33.45");
    }

    @Test
    void confidence() {
        assertThat(NutritionCalculator.confidence(85, 45)).isEqualTo(38);
        assertThat(NutritionCalculator.confidence(85, 100)).isEqualTo(85);
    }

    @Test
    void totals_roundAtEnd() {
        // 33.4 + 33.4 = 66.8 -> 67 (alohida yaxlitlansa 33 + 33 = 66 bo'lardi)
        List<MealItem> items = List.of(item("111.33", "30"), item("111.33", "30"));

        MealTotals totals = NutritionCalculator.totals(items);

        assertThat(totals.kcal()).isEqualTo(67);
        assertThat(NutritionCalculator.itemKcal(items.get(0))).isEqualTo(33);
    }

    private static MealItem item(String kcalPer100, String grams) {
        MealItem item = new MealItem();
        item.setGrams(new BigDecimal(grams));
        item.setKcalPer100(new BigDecimal(kcalPer100));
        item.setProteinPer100(new BigDecimal("10"));
        item.setFatPer100(new BigDecimal("5"));
        item.setCarbsPer100(new BigDecimal("20"));
        return item;
    }
}
