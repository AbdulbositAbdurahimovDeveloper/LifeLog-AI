package org.platform.life_log.payload.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.platform.life_log.utils.ProfileLimits;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:00
 */
public final class WeightDTO {

    private WeightDTO() {
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class LogDTO {

        @NotNull
        @DecimalMin("" + ProfileLimits.MIN_WEIGHT)
        @DecimalMax("" + ProfileLimits.MAX_WEIGHT)
        private BigDecimal kg;
    }
}
