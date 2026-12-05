package org.platform.life_log.payload.ai;

import java.math.BigDecimal;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:00
 */
// reportedCostUsd: provayder xarajatni o'zi bildirmasa null
public record AiCompletion(String text, int inputTokens, int outputTokens, BigDecimal reportedCostUsd, long latencyMs) {
}
