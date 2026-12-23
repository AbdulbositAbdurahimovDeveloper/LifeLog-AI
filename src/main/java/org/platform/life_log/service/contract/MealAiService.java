package org.platform.life_log.service.contract;

import java.util.List;
import java.util.Optional;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.payload.ai.food.AiQuestion;
import org.platform.life_log.payload.records.StoredPhoto;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 19:45
 */
public interface MealAiService {

    /**
     * AI bilan ovqat qoralamalarini yaratadi. photos bo'sh bo'lsa matnli kirish. Ovqat emas bo'lsa bo'sh
     * ro'yxat; bir xabarda bir necha ovqat vaqti aytilgan bo'lsa (rasmsiz) bir nechta ovqat.
     */
    List<Meal> draft(AppUser u, List<StoredPhoto> photos, String text);

    /** Javob berilmagan joriy savol: ishonchi past taom haqida, chegaragacha (lifelog.meal.max-questions). */
    Optional<AiQuestion> currentQuestion(Meal meal);

    /** Savol kaliti: savollar to'plami raqami * 100 + savol indeksi. Eskirgan javobni aniqlash uchun. */
    static int questionKey(Meal meal) {
        return meal.getClarificationRound() * 100 + meal.getQuestionIndex();
    }

    /** Faol ovqatning savoli, agar key hali joriy bo'lsa va savolning taomi mavjud bo'lsa; aks holda bo'sh. */
    Optional<AiQuestion> activeQuestion(Meal meal, int key);

    /** Javob AI chaqiruvini talab qiladimi (gramm javobida yo'q). */
    boolean needsAi(AiQuestion question);

    /**
     * Savolga javobni qo'llaydi va keyingi savolga o'tadi. Gramm savoli uchun yaroqsiz raqamda
     * {@link org.platform.life_log.exception.InvalidAnswerException}.
     */
    Meal answer(AppUser u, Meal meal, AiQuestion question, String answer);

    /** Taom nomini AI orqali qayta baholaydi va savollarni yangilaydi. Ovqat topilmasa NotFoodException. */
    Meal renameItem(AppUser u, long mealId, int pos, String name);

    /** Matndan yangi taomlarni qo'shadi va savollarni yangilaydi. Ovqat topilmasa NotFoodException. */
    Meal addItems(AppUser u, long mealId, String text);
}
