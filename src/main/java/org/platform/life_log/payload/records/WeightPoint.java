package org.platform.life_log.payload.records;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Created by: Abdulbosit
 * DateTime: 12/10/26 16:10
 */
public record WeightPoint(LocalDate date, BigDecimal kg) {
}
