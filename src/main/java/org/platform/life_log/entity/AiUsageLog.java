package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.platform.life_log.entity.base.AbsLongEntity;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.AiPurpose;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "ai_usage_log", indexes = {
        @Index(name = "idx_ai_usage_log_user_created_at", columnList = "user_id, created_at"),
        @Index(name = "idx_ai_usage_log_created_at", columnList = "created_at")
})
@FieldNameConstants
public class AiUsageLog extends AbsLongEntity {

    // null — odam o'chirilgan (anonimlashtirilgan hisob-kitob yozuvi)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AiProvider provider;

    @Column(nullable = false)
    private String model;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AiPurpose purpose;

    @Column(nullable = false)
    private int inputTokens;

    @Column(nullable = false)
    private int outputTokens;

    // Narx noma'lum bo'lsa null
    private BigDecimal costUsd;

    @Column(nullable = false)
    private long latencyMs;

    @Column(nullable = false)
    private boolean success;

    private String errorCode;

    private Long mealId;
}
