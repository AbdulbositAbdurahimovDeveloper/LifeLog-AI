package org.platform.life_log.repository;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.MealStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:00
 */
public interface MealRepository extends JpaRepository<Meal, Long> {

    @EntityGraph(attributePaths = "items")
    Optional<Meal> findByIdAndUserId(Long id, Long userId);

    /** Berilgan sanadan oldingi, saqlangan ovqati bor eng yaqin kun. */
    @Query("""
            select max(m.localDate) from Meal m
            where m.user.id = :userId and m.status = :status and m.localDate < :date
            """)
    Optional<LocalDate> findLatestDateBefore(
            @Param("userId") Long userId,
            @Param("status") MealStatus status,
            @Param("date") LocalDate date);

    /** Berilgan sanadan keyingi, saqlangan ovqati bor eng yaqin kun. */
    @Query("""
            select min(m.localDate) from Meal m
            where m.user.id = :userId and m.status = :status and m.localDate > :date
            """)
    Optional<LocalDate> findEarliestDateAfter(
            @Param("userId") Long userId,
            @Param("status") MealStatus status,
            @Param("date") LocalDate date);

    long countByUserIdAndStatus(Long userId, MealStatus status);

    List<Meal> findByUserIdAndStatusAndLocalDate(Long userId, MealStatus status, LocalDate localDate);

    @EntityGraph(attributePaths = "items")
    List<Meal> findByUserIdAndStatusAndLocalDateOrderByEatenAt(Long userId, MealStatus status, LocalDate localDate);

    @Modifying
    @Query("""
            update Meal m
            set m.status = :to
            where m.status = :from
            and m.createdAt < :cutoff
            """)
    int updateStatusCreatedBefore(
            @Param("from") MealStatus from,
            @Param("to") MealStatus to,
            @Param("cutoff") Instant cutoff);
}
