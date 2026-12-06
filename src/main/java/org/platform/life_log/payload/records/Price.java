package org.platform.life_log.payload.records;

import java.math.BigDecimal;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
public record Price(BigDecimal inputPerM, BigDecimal outputPerM, String source) {}
