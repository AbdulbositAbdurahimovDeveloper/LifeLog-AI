package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.platform.life_log.entity.base.AbsLongEntity;
import org.platform.life_log.enums.ActivityLevel;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.enums.Sex;

/**
 * Created by: Abdulbosit
 * DateTime: 12/8/26 10:00
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_profile")
@FieldNameConstants
public class UserProfile extends AbsLongEntity {

    // Bog'lanish emas, oddiy ustun: yosh hisoblash uchun lazy proxy kerak bo'lmasin
    @Column(nullable = false, unique = true)
    private Long userId;

    @Enumerated(EnumType.STRING)
    private Sex sex;

    private Integer birthYear;

    private Integer heightCm;

    @Column(precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Enumerated(EnumType.STRING)
    private ActivityLevel activity;

    @Enumerated(EnumType.STRING)
    private Goal goal;

    private Integer dailyTargetKcal;

    @Column(nullable = false)
    private boolean targetManual;

    @Column(nullable = false)
    private boolean onboardingCompleted;
}
