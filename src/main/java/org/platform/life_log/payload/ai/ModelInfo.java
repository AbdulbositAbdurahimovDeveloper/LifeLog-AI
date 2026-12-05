package org.platform.life_log.payload.ai;

import java.math.BigDecimal;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:00
 */
// supportsImages va narxlar provayder bermasa null
public record ModelInfo(
        String id,
        String name,
        Boolean supportsImages,
        BigDecimal inputPricePerM,
        BigDecimal outputPricePerM) {
}
