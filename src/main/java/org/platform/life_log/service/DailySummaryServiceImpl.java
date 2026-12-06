package org.platform.life_log.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.OptionalInt;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.enums.MealType;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.records.MealRow;
import org.platform.life_log.repository.MealRepository;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.meal.NutritionCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 10:00
 */
@Service
@RequiredArgsConstructor
public class DailySummaryServiceImpl implements DailySummaryService {

    private static final int WEEK_DAYS = 7;
    private static final int TITLE_MAX = 40;

    private final MealRepository mealRepository;
    private final ProfileService profileService;
    private final Clock clock;

    @Override
    public LocalDate today(AppUser u) {
        return LocalDate.now(clock.withZone(ZoneId.of(u.getTimezone())));
    }

    @Override
    @Transactional
    public DaySummary day(AppUser u, LocalDate date) {
        List<Meal> meals = mealRepository.findByUserIdAndStatusAndLocalDateOrderByEatenAt(
                u.getId(),
                MealStatus.SAVED,
                date);
        UserProfile profile = profileService.getOrCreate(u);
        Integer target = profile.getDailyTargetKcal();
        Map<MealType, Integer> kcalByType = new EnumMap<>(MealType.class);
        meals.forEach(meal -> kcalByType.merge(
                meal.getMealType(),
                NutritionCalculator.totals(meal.getItems()).kcal(),
                Integer::sum));
        List<MealItem> items = meals.stream()
                .flatMap(meal -> meal.getItems().stream())
                .toList();
        return new DaySummary(
                date,
                kcalByType,
                NutritionCalculator.totals(items),
                target == null ? OptionalInt.empty() : OptionalInt.of(target),
                profile.getGoal(),
                meals.stream()
                        .map(this::row)
                        .toList());
    }

    @Override
    @Transactional
    public List<DaySummary> week(AppUser u, LocalDate endInclusive) {
        return IntStream.rangeClosed(1, WEEK_DAYS)
                .mapToObj(i -> day(u, endInclusive.minusDays(WEEK_DAYS - i)))
                .toList();
    }

    @Override
    public Optional<LocalDate> previousDayWithMeals(AppUser u, LocalDate before) {
        return mealRepository.findLatestDateBefore(u.getId(), MealStatus.SAVED, before);
    }

    @Override
    public Optional<LocalDate> nextDayWithMeals(AppUser u, LocalDate after, LocalDate today) {
        return mealRepository.findEarliestDateAfter(u.getId(), MealStatus.SAVED, after)
                .filter(d -> !d.isAfter(today));
    }

    private MealRow row(Meal meal) {
        String title = String.join(", ", meal.getItems().stream()
                .map(MealItem::getName)
                .toList());
        if (title.length() > TITLE_MAX) {
            title = title.substring(0, TITLE_MAX - 1) + "…";
        }
        return new MealRow(
                meal.getId(),
                meal.getMealType(),
                title,
                NutritionCalculator.totals(meal.getItems()).kcal());
    }
}
