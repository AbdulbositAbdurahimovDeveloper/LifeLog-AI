package org.platform.life_log.service.contract;

import java.time.LocalDate;
import java.util.List;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.DaySummary;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 10:00
 */
public interface DailySummaryService {

    /** Foydalanuvchi vaqt zonasidagi bugungi sana. */
    LocalDate today(AppUser u);

    /** Faqat SAVED ovqatlar. */
    DaySummary day(AppUser u, LocalDate date);

    /** 7 kun, eskisi birinchi, endInclusive oxirgi. */
    List<DaySummary> week(AppUser u, LocalDate endInclusive);
}
