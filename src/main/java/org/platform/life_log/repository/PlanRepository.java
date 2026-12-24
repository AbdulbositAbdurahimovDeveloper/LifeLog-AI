package org.platform.life_log.repository;

import java.util.Optional;
import org.platform.life_log.entity.Plan;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 10:00
 */
public interface PlanRepository extends MyJpaRepository<Plan, Long> {

    Optional<Plan> findByCode(String code);
}
