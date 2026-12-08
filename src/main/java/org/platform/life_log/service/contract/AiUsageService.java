package org.platform.life_log.service.contract;

import java.util.List;
import org.platform.life_log.payload.records.UsageRecord;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
public interface AiUsageService {

    /** Yozilgan qator id'si: ovqat keyin yaratilsa, shu id orqali unga bog'lanadi. */
    long record(UsageRecord record);

    /** AI chaqiruvi ovqatdan oldin yoziladi: ovqat yaratilgach qatorlar unga bog'lanadi. */
    void linkToMeal(List<Long> usageIds, long mealId);
}
