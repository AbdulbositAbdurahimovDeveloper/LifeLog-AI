package org.platform.life_log.service.contract;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 10:20
 */
public interface AppSettingService {

    /** FREE tarifdagilar uchun umumiy kunlik token chegarasi; qator yo'q bo'lsa IllegalStateException. */
    long freePoolDailyTokens();

    void setFreePoolDailyTokens(long tokens);
}
