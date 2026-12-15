package org.platform.life_log.service.contract;

import java.time.Instant;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Plan;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 10:20
 */
public interface PlanService {

    Plan free();

    /** planExpiresAt o'tib ketgan bo'lsa FREE, aks holda odamning tarifi. */
    Plan effective(AppUser u);

    boolean isFree(AppUser u);

    /** Odamga qo'yilgan alohida limit bo'lsa shu, aks holda tarif limiti (token/kun). */
    int dailyTokenLimit(AppUser u);

    int maxPhotosPerMessage(AppUser u);

    /** To'lov tizimi keyin shu metodni chaqiradi; expiresAt null — muddatsiz. */
    void assign(long userId, String planCode, Instant expiresAt);
}
