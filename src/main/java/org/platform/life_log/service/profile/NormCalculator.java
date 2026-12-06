package org.platform.life_log.service.profile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.OptionalInt;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.enums.ActivityLevel;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.enums.Sex;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/8/26 10:10
 */
@Component
@RequiredArgsConstructor
public class NormCalculator {

    private static final BigDecimal TEN = BigDecimal.TEN;

    private final AppProp appProp;

    /** Mifflin-St Jeor: BMR x faollik x maqsad; LOSE bo'lsa pastki chegaradan kam bo'lmaydi. */
    public OptionalInt calculate(
            Sex sex,
            int age,
            int heightCm,
            BigDecimal weightKg,
            ActivityLevel activity,
            Goal goal) {
        AppProp.Norm norm = appProp.getNorm();
        if (age < norm.getMinAge()) {
            return OptionalInt.empty();
        }
        BigDecimal bmr = weightKg.multiply(TEN)
                .add(BigDecimal.valueOf(heightCm).multiply(new BigDecimal("6.25")))
                .subtract(BigDecimal.valueOf(5L * age))
                .add(BigDecimal.valueOf(sex == Sex.MALE ? 5 : -161));
        BigDecimal kcal = bmr
                .multiply(norm.getActivityFactors().get(activity))
                .multiply(norm.getGoalFactors().get(goal));
        if (goal == Goal.LOSE) {
            kcal = kcal.max(BigDecimal.valueOf(loseFloor(sex)));
        }
        return OptionalInt.of(kcal.divide(TEN, 0, RoundingMode.HALF_UP).multiply(TEN).intValue());
    }

    /** Jins noma'lum bo'lsa yuqori chegara olinadi. */
    public int loseFloor(Sex sex) {
        var floors = appProp.getNorm().getLoseFloor();
        return sex == null ? Collections.max(floors.values()) : floors.get(sex);
    }
}
