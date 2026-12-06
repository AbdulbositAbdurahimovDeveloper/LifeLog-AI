package org.platform.life_log.service.ai.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.platform.life_log.payload.records.Price;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
public final class CostCalculator {

    private static final BigDecimal PER_MILLION = BigDecimal.valueOf(1_000_000);

    private CostCalculator() {}

    public static BigDecimal cost(Price price, int inputTokens, int outputTokens) {
        return price.inputPerM().multiply(BigDecimal.valueOf(inputTokens))
                .add(price.outputPerM().multiply(BigDecimal.valueOf(outputTokens)))
                .divide(PER_MILLION, 8, RoundingMode.HALF_UP);
    }
}
