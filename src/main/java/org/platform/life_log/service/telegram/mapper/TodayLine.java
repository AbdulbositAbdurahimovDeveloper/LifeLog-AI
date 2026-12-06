package org.platform.life_log.service.telegram.mapper;

import java.util.OptionalInt;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:59
 */
@Component
@RequiredArgsConstructor
public class TodayLine {

    private final MealService mealService;
    private final ProfileService profileService;
    private final Msg msg;

    public String render(AppUser u) {
        String total = Numbers.group(mealService.todayTotalKcal(u));
        OptionalInt target = profileService.dailyTarget(u);
        return target.isPresent()
                ? msg.t("meal.today_line_target", total, Numbers.group(target.getAsInt()))
                : msg.t("meal.today_line", total);
    }
}
