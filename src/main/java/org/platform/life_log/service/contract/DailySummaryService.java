package org.platform.life_log.service.contract;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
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

    /** Berilgan sanadan oldingi, ovqati saqlangan eng yaqin kun (bo'sh kunlar o'tkazib yuboriladi). */
    Optional<LocalDate> previousDayWithMeals(AppUser u, LocalDate before);

    /** Berilgan sanadan keyingi, ovqati saqlangan eng yaqin kun, lekin bugundan oshmaydi. */
    Optional<LocalDate> nextDayWithMeals(AppUser u, LocalDate after, LocalDate today);
}
