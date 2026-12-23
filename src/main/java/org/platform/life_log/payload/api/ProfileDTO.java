package org.platform.life_log.payload.api;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.platform.life_log.enums.ActivityLevel;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.enums.Sex;
import org.platform.life_log.utils.ProfileLimits;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:00
 */
public final class ProfileDTO {

    private ProfileDTO() {
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class ResponseDTO {

        private Sex sex;
        private Integer age;
        private Integer heightCm;
        private BigDecimal weightKg;
        private ActivityLevel activity;
        private Goal goal;
        private Integer dailyTargetKcal;
        private boolean targetManual;
        // qo'lda qo'yilgan norma xavfsiz chegaradan past (faqat PATCH javobida)
        private Boolean belowFloor;
        private boolean onboardingCompleted;
        private String timezone;
        private boolean reminderEnabled;
        private LocalTime reminderTime;
    }

    // Faqat berilgan maydonlar o'zgaradi
    @Getter
    @Setter
    @NoArgsConstructor
    public static class UpdateDTO {

        private Sex sex;

        @Min(ProfileLimits.MIN_AGE)
        @Max(ProfileLimits.MAX_AGE)
        private Integer age;

        @Min(ProfileLimits.MIN_HEIGHT)
        @Max(ProfileLimits.MAX_HEIGHT)
        private Integer heightCm;

        @DecimalMin("" + ProfileLimits.MIN_WEIGHT)
        @DecimalMax("" + ProfileLimits.MAX_WEIGHT)
        private BigDecimal weightKg;

        // true: weightKg yangi o'lchov (tarixga bugungi nuqta); aks holda oxirgi yozuvni to'g'rilash
        private Boolean weightIsNew;

        private ActivityLevel activity;
        private Goal goal;

        // qo'lda kunlik norma; avtomatik normaga qaytish uchun autoTarget=true
        @Min(ProfileLimits.MIN_TARGET)
        @Max(ProfileLimits.MAX_TARGET)
        private Integer manualTarget;

        private Boolean autoTarget;

        // IANA nomi, masalan Asia/Tashkent
        @Size(max = ProfileLimits.MAX_ZONE_LENGTH)
        private String timezone;

        private Boolean reminderEnabled;
        private LocalTime reminderTime;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class LimitsDTO {

        private String plan;
        private Instant planExpiresAt;
        private int dailyTokenLimit;
        private long usedToday;
    }
}
