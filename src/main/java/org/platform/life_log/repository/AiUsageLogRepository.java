package org.platform.life_log.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.platform.life_log.entity.AiUsageLog;
import org.platform.life_log.payload.records.UsageSummary;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
public interface AiUsageLogRepository extends JpaRepository<AiUsageLog, Long> {

    String SUMMARY = """
            new org.platform.life_log.payload.records.UsageSummary(
                count(l),
                coalesce(sum(l.inputTokens), 0L),
                coalesce(sum(l.outputTokens), 0L),
                sum(l.costUsd))
            """;

    @Query("select " + SUMMARY + " from AiUsageLog l where l.createdAt >= :from and l.createdAt < :to")
    UsageSummary overall(@Param("from") Instant from, @Param("to") Instant to);

    @Query("select " + SUMMARY + " from AiUsageLog l"
            + " where l.user.id = :userId and l.createdAt >= :from and l.createdAt < :to")
    UsageSummary forUser(
            @Param("userId") long userId,
            @Param("from") Instant from,
            @Param("to") Instant to);

    // Qator: [userId, UsageSummary], oylik xarajat kamayish tartibida
    @Query("select l.user.id, " + SUMMARY + " from AiUsageLog l"
            + " where l.createdAt >= :from and l.createdAt < :to and l.user.id is not null"
            + " group by l.user.id order by coalesce(sum(l.costUsd), 0) desc, count(l) desc")
    List<Object[]> topUsers(
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable page);

    // Qator: [provider, model, UsageSummary]
    @Query("select l.provider, l.model, " + SUMMARY + " from AiUsageLog l"
            + " where l.createdAt >= :from and l.createdAt < :to"
            + " group by l.provider, l.model")
    List<Object[]> perModel(@Param("from") Instant from, @Param("to") Instant to);

    // Qator: [sana (zona bo'yicha), so'rovlar, input, output, xarajat, faol odamlar]
    @Query(value = """
            select cast(timezone(:zone, created_at) as date), count(*),
                   coalesce(sum(input_tokens), 0), coalesce(sum(output_tokens), 0),
                   sum(cost_usd), count(distinct user_id)
            from ai_usage_log
            where created_at >= :from and created_at < :to
            group by 1
            """, nativeQuery = true)
    List<Object[]> daily(@Param("zone") String zone, @Param("from") Instant from, @Param("to") Instant to);

    @Query("select max(l.createdAt) from AiUsageLog l where l.user.id = :userId")
    Optional<Instant> lastRequestAt(@Param("userId") long userId);

    // Bog'langan qatorga tegilmaydi
    @Transactional
    @Modifying
    @Query("""
            update AiUsageLog l
            set l.mealId = :mealId
            where l.id in :ids and l.mealId is null
            """)
    void linkToMeal(@Param("ids") List<Long> ids, @Param("mealId") long mealId);
}
