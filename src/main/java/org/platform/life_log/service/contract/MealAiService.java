package org.platform.life_log.service.contract;

import java.util.List;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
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
}
