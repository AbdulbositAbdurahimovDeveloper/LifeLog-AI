package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
public interface DailyLimitService {

    /** Bugungi hisobni bittaga oshiradi; limitdan oshsa false. Adminlar uchun doim true. */
    boolean tryConsume(AppUser user);

    /** Adminlar uchun Integer.MAX_VALUE. */
    int remaining(AppUser user);
}
