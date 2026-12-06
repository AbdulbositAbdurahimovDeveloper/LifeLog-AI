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

    /** 25–300 kg; profil vazni va norma yangilanadi. Oraliqdan tashqari qiymatda IllegalArgumentException. */
    WeightProgress log(AppUser u, BigDecimal kg);

    /** Oxirgi {@code days} kundagi vazn nuqtalari (har kun uchun oxirgisi), foydalanuvchi vaqt zonasida. */
    List<WeightPoint> history(AppUser u, int days);
}
