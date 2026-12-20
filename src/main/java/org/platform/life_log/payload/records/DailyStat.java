package org.platform.life_log.payload.records;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Created by: Abdulbosit
 * DateTime: 12/20/26 18:00
 */
// costUsd null: narx noma'lum; activeUsers — shu kuni kamida bitta AI so'rov yuborganlar, newUsers — shu kuni ro'yxatdan o'tganlar
public record DailyStat(
        LocalDate date,
        long requests,
        long inputTokens,
        long outputTokens,
        BigDecimal costUsd,
        long activeUsers,
        long newUsers) {
}
