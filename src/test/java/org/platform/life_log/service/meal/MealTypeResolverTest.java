package org.platform.life_log.service.meal;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalTime;
import org.junit.jupiter.api.Test;
import org.platform.life_log.enums.MealType;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:00
 */
class MealTypeResolverTest {

    @Test
    void mealType_windows() {
        assertThat(MealTypeResolver.resolve(LocalTime.of(5, 0))).isEqualTo(MealType.BREAKFAST);
        assertThat(MealTypeResolver.resolve(LocalTime.of(10, 59))).isEqualTo(MealType.BREAKFAST);
        assertThat(MealTypeResolver.resolve(LocalTime.of(11, 0))).isEqualTo(MealType.LUNCH);
        assertThat(MealTypeResolver.resolve(LocalTime.of(15, 59))).isEqualTo(MealType.LUNCH);
        assertThat(MealTypeResolver.resolve(LocalTime.of(16, 0))).isEqualTo(MealType.DINNER);
        assertThat(MealTypeResolver.resolve(LocalTime.of(21, 59))).isEqualTo(MealType.DINNER);
        assertThat(MealTypeResolver.resolve(LocalTime.of(22, 0))).isEqualTo(MealType.SNACK);
        assertThat(MealTypeResolver.resolve(LocalTime.of(4, 59))).isEqualTo(MealType.SNACK);
    }
}
