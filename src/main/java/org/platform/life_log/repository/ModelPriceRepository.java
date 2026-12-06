package org.platform.life_log.repository;

import java.time.LocalDate;
import java.util.Optional;
import org.platform.life_log.entity.ModelPrice;
import org.platform.life_log.enums.AiProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
public interface ModelPriceRepository extends JpaRepository<ModelPrice, Long> {

    @Query("""
            select p from ModelPrice p
            where p.provider = :provider
              and p.model = :model
              and p.effectiveFrom <= :date
            order by p.effectiveFrom desc
            limit 1
            """)
    Optional<ModelPrice> findLatest(
            @Param("provider") AiProvider provider,
            @Param("model") String model,
            @Param("date") LocalDate date);

    Optional<ModelPrice> findByProviderAndModelAndEffectiveFrom(
            AiProvider provider, String model, LocalDate effectiveFrom);
}
