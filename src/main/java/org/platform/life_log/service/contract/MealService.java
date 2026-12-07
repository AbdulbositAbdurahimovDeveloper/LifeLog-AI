package org.platform.life_log.service.contract;

import java.math.BigDecimal;
import java.time.Instant;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.MealInputType;
import org.platform.life_log.enums.MealType;
import org.platform.life_log.payload.ai.food.AnalysisOutcome;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:30
 */
public interface MealService {

    /** mealType null bo'lsa yuborilgan vaqtdan (nonushta/tushlik/kechki/gazak). */
    Meal createDraft(
            AppUser u,
            MealInputType type,
            String caption,
            AnalysisOutcome outcome,
            MealType mealType,
            Instant eatenAt);

    Meal get(AppUser u, long mealId);

    Meal setBotMessageId(AppUser u, long mealId, long messageId);

    Meal applyGrams(AppUser u, long mealId, int position, BigDecimal grams, boolean correction);

    Meal advanceQuestion(AppUser u, long mealId);

    Meal replaceItems(AppUser u, long mealId, AnalysisOutcome outcome);

    Meal renameItem(AppUser u, long mealId, int position, AnalysisOutcome per100Source);

    Meal addItems(AppUser u, long mealId, AnalysisOutcome outcome);

    Meal removeItem(AppUser u, long mealId, int position);

    Meal changeType(AppUser u, long mealId, MealType type);

    Meal confirm(AppUser u, long mealId);

    Meal cancel(AppUser u, long mealId);

    Meal softDelete(AppUser u, long mealId);

    int expireDrafts(Instant now);

    int todayTotalKcal(AppUser u);
}
