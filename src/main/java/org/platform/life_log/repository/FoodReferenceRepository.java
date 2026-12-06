package org.platform.life_log.repository;

import java.util.Optional;
import org.platform.life_log.entity.FoodReference;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:00
 */
public interface FoodReferenceRepository extends JpaRepository<FoodReference, Long> {

    Optional<FoodReference> findByCanonicalName(String canonicalName);
}
