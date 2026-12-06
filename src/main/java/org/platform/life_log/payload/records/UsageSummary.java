package org.platform.life_log.payload.records;

import java.math.BigDecimal;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:10
 */
// costUsd null: narx noma'lum (hamma yozuvda narx yo'q yoki yozuv yo'q)
public record UsageSummary(long requests, long inputTokens, long outputTokens, BigDecimal costUsd) {
}
