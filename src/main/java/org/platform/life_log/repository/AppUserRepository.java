package org.platform.life_log.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.enums.UserState;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:20
 */
public interface AppUserRepository extends MyJpaRepository<AppUser, Long>, JpaSpecificationExecutor<AppUser> {

    Optional<AppUser> findByTelegramId(Long telegramId);

    Optional<AppUser> findByEmail(String email);

    Optional<AppUser> findByGoogleId(String googleId);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    @Query("""
            select u from AppUser u
            where u.role = :role
            order by u.createdAt
            """)
    List<AppUser> findAllByRole(@Param("role") Role role);

    // sayt yoki ilovaga kirgan (muddati o'tmagan seansi bor) odamlar
    @Query("""
            select u from AppUser u
            where u.role in :roles
              and exists (select 1 from RefreshToken t
                          where t.user = u and t.revokedAt is null and t.expiresAt > :now)
            """)
    List<AppUser> findSignedIn(@Param("roles") Collection<Role> roles, @Param("now") Instant now);

    // Faqat shu ustunlar yoziladi: eskirgan AppUser nusxasi rol/limitni qaytarib yozib yubormasin
    @Modifying
    @Query("""
            update AppUser u
            set u.lastSeenAt = :at
            where u.id = :id
            """)
    void updateLastSeenAt(@Param("id") Long id, @Param("at") Instant at);

    @Modifying
    @Query("""
            update AppUser u
            set u.state = :state,
                u.statePayload = :payload
            where u.id = :id
            """)
    void updateState(
            @Param("id") Long id,
            @Param("state") UserState state,
            @Param("payload") Map<String, Object> payload);

    // register tranzaksiyasiz. Shu orada email tasdiqlangan bo'lsa parolga tegilmaydi va 0 qaytadi
    @Transactional
    @Modifying
    @Query("""
            update AppUser u
            set u.passwordHash = null
            where u.id = :id
              and u.emailVerified = false
            """)
    int clearUnverifiedPassword(@Param("id") Long id);

    @Modifying
    @Query("""
            update AppUser u
            set u.aiTestMode = :value
            where u.id = :id
            """)
    void updateAiTestMode(@Param("id") Long id, @Param("value") boolean value);

    @Modifying
    @Query("""
            update AppUser u
            set u.timezone = :tz
            where u.id = :id
            """)
    void updateTimezone(@Param("id") Long id, @Param("tz") String tz);

    @Modifying
    @Query("""
            update AppUser u
            set u.reminderTime = :time,
                u.reminderEnabled = :enabled
            where u.id = :id
            """)
    void updateReminder(@Param("id") Long id, @Param("time") LocalTime time, @Param("enabled") boolean enabled);

    @Modifying
    @Query("""
            update AppUser u
            set u.aiTestMode = false
            where u.aiTestMode = true
            """)
    void clearAiTestMode();

    @Query("""
            select u from AppUser u
            where u.role in :roles
              and u.reminderEnabled = true
              and (u.telegramId is not null
                   or exists (select 1 from RefreshToken t
                              where t.user = u and t.revokedAt is null and t.expiresAt > :now))
            """)
    List<AppUser> findReminderCandidates(@Param("roles") Collection<Role> roles, @Param("now") Instant now);

    // Jobda tranzaksiya yo'q, shuning uchun shu yerda
    @Transactional
    @Modifying
    @Query("""
            update AppUser u
            set u.lastReminderDate = :date
            where u.id = :id
            """)
    void updateLastReminderDate(@Param("id") Long id, @Param("date") LocalDate date);

    long countByRole(Role role);

    long countByLastSeenAtGreaterThanEqual(Instant since);

    long countByCreatedAtGreaterThanEqual(Instant since);

    // Qator: [sana (zona bo'yicha), ro'yxatdan o'tganlar soni]
    @Query(value = """
            select cast(timezone(:zone, created_at) as date), count(*)
            from app_user
            where created_at >= :from and created_at < :to
            group by 1
            """, nativeQuery = true)
    List<Object[]> signupsPerDay(@Param("zone") String zone, @Param("from") Instant from, @Param("to") Instant to);

    @Override
    default AppUser findByIdOrElseThrow(Long id) {
        return findByIdOrElseThrow(id, "USER_NOT_FOUND");
    }
}
