package org.platform.life_log.payload.api;

import java.time.LocalDate;
import org.platform.life_log.payload.records.DaySummary;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:00
 */
public final class DayDTO {

    private DayDTO() {
    }

    // previousDate/nextDate: ovqati saqlangan eng yaqin kunlar, bo'lmasa null
    public record ResponseDTO(DaySummary summary, LocalDate previousDate, LocalDate nextDate) {
    }
}
