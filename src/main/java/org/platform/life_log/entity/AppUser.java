package org.platform.life_log.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.platform.life_log.entity.base.AbsLongEntity;
import org.platform.life_log.enums.Role;
import org.platform.life_log.enums.UserState;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:15
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@DynamicUpdate
@Table(name = "app_user")
@FieldNameConstants
public class AppUser extends AbsLongEntity {

    // null — faqat web'dan ro'yxatdan o'tgan odam
    @Column(unique = true)
    private Long telegramId;

    // kichik harfda; null — faqat Telegram orqali kirgan odam
    @Column(unique = true, length = 254)
    private String email;

    @Column(length = 100)
    private String passwordHash;

    @Column(nullable = false)
    private boolean emailVerified;

    // Google "sub"; null — Google ulanmagan
    @Column(unique = true, length = 64)
    private String googleId;

    @Column(length = 512)
    private String avatarUrl;

    private String username;

    private String firstName;

    private String lastName;

    private String languageCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.BLOCKED;

    @Column(nullable = false)
    private String uiLanguage = "uz";

    @Column(nullable = false)
    private String timezone = "Asia/Tashkent";

    @Column(nullable = false)
    private LocalTime reminderTime = LocalTime.of(21, 0);

    @Column(nullable = false)
    private boolean reminderEnabled = true;

    private LocalDate lastReminderDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserState state = UserState.IDLE;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> statePayload;

    private Instant accessRequestedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "access_decided_by")
    private AppUser accessDecidedBy;

    private Instant accessDecidedAt;

    private Integer dailyAiLimit;

    // EAGER: open-in-view o'chiq, tarif tranzaksiyadan tashqarida ham o'qiladi
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

    // null — muddatsiz; o'tib ketgan bo'lsa samarali tarif FREE
    private Instant planExpiresAt;

    @Column(nullable = false)
    private boolean aiTestMode;

    private Instant lastSeenAt;

    // faqat role == BLOCKED bo'lganda to'ldirilgan
    private Instant blockedAt;

    @Column(length = 500)
    private String blockedReason;

    // blokdan chiqarilganda shu rol tiklanadi; null — USER
    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private Role roleBeforeBlock;
}
