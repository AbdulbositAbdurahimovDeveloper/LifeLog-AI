package org.platform.life_log.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.platform.life_log.entity.WeightLog;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:10
 */
public interface WeightLogRepository extends MyJpaRepository<WeightLog, Long> {

    boolean existsByUserId(Long userId);

    long countByUserId(Long userId);

    List<WeightLog> findByUserIdAndLoggedAtGreaterThanEqualOrderByLoggedAtAsc(
            Long userId,
            Instant from);

    Optional<WeightLog> findFirstByUserIdOrderByLoggedAtAsc(Long userId);

    Optional<WeightLog> findFirstByUserIdOrderByLoggedAtDesc(Long userId);

    Optional<WeightLog> findFirstByUserIdAndLoggedAtLessThanEqualOrderByLoggedAtDesc(
            Long userId,
            Instant at);
}
