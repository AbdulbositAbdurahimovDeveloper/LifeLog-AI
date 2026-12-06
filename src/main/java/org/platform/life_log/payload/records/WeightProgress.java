package org.platform.life_log.payload.records;

import java.math.BigDecimal;
import java.util.OptionalInt;

/**
 * O'zgarishlar nullable: birinchi yozuvda yoki 7 kun oldingi yozuv yo'qligida null.
 *
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:10
 */
public record WeightProgress(
        BigDecimal current,
        BigDecimal changeSinceFirst,
        BigDecimal changeSince7Days,
        OptionalInt newTarget) {
}
