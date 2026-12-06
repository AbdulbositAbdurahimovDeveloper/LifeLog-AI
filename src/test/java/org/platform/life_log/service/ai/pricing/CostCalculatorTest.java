package org.platform.life_log.service.ai.pricing;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.platform.life_log.payload.records.Price;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
class CostCalculatorTest {

    @Test
    void cost() {
        BigDecimal cost = CostCalculator.cost(new Price(new BigDecimal("2.5"), BigDecimal.TEN, "X"), 1000, 500);

        assertThat(cost).isEqualByComparingTo("0.0075");
        assertThat(cost.scale()).isEqualTo(8);
    }
}
