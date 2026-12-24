package org.platform.life_log.service.contract;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.OptionalInt;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.enums.ActivityLevel;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.enums.Sex;
import org.platform.life_log.payload.records.ManualTargetResult;

/**
 * Created by: Abdulbosit
 * DateTime: 12/8/26 10:20
 */
public interface ProfileService {

    UserProfile getOrCreate(AppUser u);

    /** Profil yaratmaydi: bugungi qatorni ko'rsatishda ishlatiladi. */
    OptionalInt dailyTarget(AppUser u);

    /** birthYear bo'sh bo'lmaganda chaqiriladi. */
    int age(UserProfile p);

    boolean isUnderage(UserProfile p);

    /** target_manual bo'lsa o'zgartirmaydi; hisoblab bo'lmasa eski normani o'chiradi. */
    OptionalInt recalcTarget(AppUser u);

    ManualTargetResult setManualTarget(AppUser u, int kcal);

    /** Avtomatik normaga qaytadi. */
    OptionalInt clearManualTarget(AppUser u);

    void setSex(AppUser u, Sex sex);

    void setAge(AppUser u, int age);

    void setHeight(AppUser u, int heightCm);

    /** Faqat profil ustuni. Tarix ham yozilishi uchun WeightService orqali chaqiriladi. */
    void setWeight(AppUser u, BigDecimal weightKg);

    void setActivity(AppUser u, ActivityLevel activity);

    /** null — maqsad yo'q (18 yoshgacha). */
    void setGoal(AppUser u, Goal goal);

    void completeOnboarding(AppUser u);

    void setTimezone(AppUser u, String zoneId);

    /** Vaqtni daqiqagacha saqlaydi va eslatmani yoqadi. */
    void setReminderTime(AppUser u, LocalTime time);

    /** Saqlangan vaqti bilan yoqadi. */
    void enableReminder(AppUser u);

    void disableReminder(AppUser u);
}
