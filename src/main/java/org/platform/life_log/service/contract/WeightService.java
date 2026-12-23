package org.platform.life_log.service.contract;

import java.math.BigDecimal;
import java.util.List;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.WeightPoint;
import org.platform.life_log.payload.records.WeightProgress;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:10
 */
public interface WeightService {

    /** Yangi o'lchov. 25–300 kg; profil vazni va norma yangilanadi. Oraliqdan tashqarida IllegalArgumentException. */
    WeightProgress log(AppUser u, BigDecimal kg);

    /**
     * Xato yozilgan vaznni to'g'rilaydi: tarixdagi oxirgi yozuv almashadi, sanasi o'zgarmaydi. Hali yozuv
     * bo'lmasa, bu birinchi o'lchov. Normani chaqiruvchi qayta hisoblaydi. 25–300 kg.
     */
    void correct(AppUser u, BigDecimal kg);

    /** Oxirgi {@code days} kundagi barcha o'lchovlar (eskisidan yangisiga), foydalanuvchi vaqt zonasida. */
    List<WeightPoint> history(AppUser u, int days);
}
