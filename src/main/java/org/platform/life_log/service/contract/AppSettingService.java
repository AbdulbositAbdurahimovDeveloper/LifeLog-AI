package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 10:20
 */
public interface AppSettingService {

    /** FREE tarifdagilar uchun umumiy kunlik token chegarasi; qator yo'q bo'lsa ENTITY_NOT_FOUND (404). */
    long freePoolDailyTokens();

    /** Jurnalga yoziladi. */
    void setFreePoolDailyTokens(long tokens, AppUser admin);
}
