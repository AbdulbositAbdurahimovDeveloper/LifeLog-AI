package org.platform.life_log.repository;

import java.util.Optional;
import org.platform.life_log.entity.Plan;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 10:00
 */
public interface PlanRepository extends JpaRepository<Plan, Long> {

    Optional<Plan> findByCode(String code);
}
