package org.platform.life_log.service.contract;

import java.math.BigDecimal;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.WeightProgress;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:10
 */
public interface WeightService {

    /** 25–300 kg; profil vazni va norma yangilanadi. Oraliqdan tashqari qiymatda IllegalArgumentException. */
    WeightProgress log(AppUser u, BigDecimal kg);
}
