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

    /**
     * Savol javobidan keyingi AI natijasi: ro'yxatdagi taomlar yangilanadi, taom qo'shilmaydi va o'chirilmaydi.
     * Qo'lda kiritilgan gramm va to'g'rilangan taomlar saqlanadi. questionKey eskirgan bo'lsa hech narsa o'zgarmaydi.
     */
    Meal applyAnswer(AppUser u, long mealId, int questionKey, AnalysisOutcome outcome);

    /** Faqat position'dagi taomni va savollarni yangilaydi. round eskirgan bo'lsa MealNotActiveException. */
    Meal renameItem(AppUser u, long mealId, int position, int round, AnalysisOutcome outcome);

    /** Natijadagi ro'yxatda yo'q taomlarni qo'shadi, savollarni yangilaydi. Yangi taom bo'lmasa NotFoodException. */
    Meal addItems(AppUser u, long mealId, int round, AnalysisOutcome outcome);

    /** Qolgan savollar o'z taomida qoladi. Oxirgi taom o'chirilmaydi: MEAL_LAST_ITEM. */
    Meal removeItem(AppUser u, long mealId, int position);

    Meal changeType(AppUser u, long mealId, MealType type);

    Meal confirm(AppUser u, long mealId);

    /** Faqat qoralama: eski kartadagi "Bekor qilish" saqlangan ovqatni o'chirmaydi. */
    Meal cancel(AppUser u, long mealId);

    /** Saqlangan ovqat tarix va kun hisobidan chiqadi, bazada DELETED bo'lib qoladi. */
    Meal delete(AppUser u, long mealId);

    int expireDrafts(Instant now);
}
