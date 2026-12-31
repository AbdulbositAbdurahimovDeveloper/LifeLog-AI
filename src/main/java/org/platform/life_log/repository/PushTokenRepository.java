package org.platform.life_log.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.platform.life_log.entity.PushToken;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:09
 */
public interface PushTokenRepository extends MyJpaRepository<PushToken, Long> {

    boolean existsBySessionIdAndLastSeenAtAfter(UUID sessionId, Instant after);

    @Query("select t.token from PushToken t where t.user.id = :userId and t.lastSeenAt > :after")
    List<String> findTokens(@Param("userId") Long userId, @Param("after") Instant after);

    long countByLastSeenAtAfter(Instant after);

    long countByUserIdAndLastSeenAtAfter(Long userId, Instant after);

    // atomik: bir token ikki tabdan birga kelsa ham bitta yozuv; boshqa odamniki bo'lsa yangi egasiga o'tadi
    @Modifying
    @Query(value = """
            insert into push_token (user_id, session_id, token, platform, last_seen_at, created_at, updated_at)
            values (:userId, :sessionId, :token, :platform, :now, :now, :now)
            on conflict (token) do update
            set user_id = excluded.user_id,
                session_id = excluded.session_id,
                platform = excluded.platform,
                last_seen_at = excluded.last_seen_at,
                updated_at = excluded.updated_at
            """, nativeQuery = true)
    void upsert(
            @Param("userId") Long userId,
            @Param("sessionId") UUID sessionId,
            @Param("token") String token,
            @Param("platform") String platform,
            @Param("now") Instant now);

    @Modifying
    @Query("delete from PushToken t where t.sessionId = :sessionId and t.token <> :token")
    void deleteOthersOfSession(@Param("sessionId") UUID sessionId, @Param("token") String token);

    @Modifying
    @Query("delete from PushToken t where t.sessionId = :sessionId")
    void deleteBySessionId(@Param("sessionId") UUID sessionId);

    @Modifying
    @Query("delete from PushToken t where t.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);

    // fon vazifalarida tranzaksiya yo'q, shuning uchun shu yerda
    @Transactional
    @Modifying
    @Query("delete from PushToken t where t.token = :token")
    void deleteByToken(@Param("token") String token);

    @Transactional
    @Modifying
    @Query("delete from PushToken t where t.lastSeenAt < :before")
    int deleteUnseenSince(@Param("before") Instant before);
}
