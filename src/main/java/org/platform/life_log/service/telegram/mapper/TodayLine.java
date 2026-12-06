package org.platform.life_log.service.telegram.mapper;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:59
 */
@Component
@RequiredArgsConstructor
public class TodayLine {

    private final MealService mealService;
    private final Msg msg;

    public String render(AppUser u) {
        return msg.t("meal.today_line", String.valueOf(mealService.todayTotalKcal(u)));
    }
}
