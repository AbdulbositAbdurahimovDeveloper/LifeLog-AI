package org.platform.life_log.payload.records;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 01:10
 */
// Admin "Odamlar" kartasi uchun: rollar bo'yicha son, bugun faol va 7 kunda qo'shilganlar
public record PeopleCounts(long total, long admins, long users, long blocked, long activeToday, long newThisWeek) {
}
