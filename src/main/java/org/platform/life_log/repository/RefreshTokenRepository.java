package org.platform.life_log.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.platform.life_log.entity.RefreshToken;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 21:10
 */
public interface RefreshTokenRepository extends MyJpaRepository<RefreshToken, Long> {

    @Query("select t from RefreshToken t join fetch t.user where t.tokenHash = :hash")
    Optional<RefreshToken> findByTokenHash(@Param("hash") String hash);

    @Modifying
    @Query("update RefreshToken t set t.revokedAt = :at where t.familyId = :familyId and t.revokedAt is null")
    void revokeFamily(@Param("familyId") UUID familyId, @Param("at") Instant at);

    @Modifying
    @Query("update RefreshToken t set t.revokedAt = :at where t.user.id = :userId and t.revokedAt is null")
    void revokeAllOfUser(@Param("userId") Long userId, @Param("at") Instant at);
}
