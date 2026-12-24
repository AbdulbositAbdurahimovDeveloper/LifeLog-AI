package org.platform.life_log.service.contract;

import org.platform.life_log.entity.AppUser;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
public interface DailyLimitService {

    /**
     * AI chaqiruvidan oldin: ishlatilgan token limitdan oshgan bo'lsa DailyLimitExceededException.
     * Adminlar uchun limit yo'q. Limit yumshoq: oxirgi so'rov uni biroz oshirishi mumkin.
     */
    void requireBudget(AppUser u);

    /** Chaqiruvdan keyin: odamning kunlik hisobiga, FREE bo'lsa (admin emas) umumiy hisobga ham qo'shadi. */
    void addUsage(AppUser u, int tokens);

    /** Kun hamma uchun Toshkent bo'yicha, odamning vaqt zonasiga bog'liq emas. */
    long usedToday(AppUser u);

    long poolUsedToday();
}
