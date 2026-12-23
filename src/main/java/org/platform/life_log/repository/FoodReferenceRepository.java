package org.platform.life_log.repository;

import java.math.BigDecimal;
import org.platform.life_log.entity.FoodReference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:00
 */
public interface FoodReferenceRepository extends JpaRepository<FoodReference, Long> {

    /**
     * Yo'q bo'lsa qo'shadi, bor bo'lsa sanog'ini oshiradi; id qaytaradi. Bitta so'rov: parallel yozuvda xato
     * chiqmaydi va sanoq yo'qolmaydi. 100 g qiymatlarini faqat trusted (qadoq yorlig'i) almashtiradi.
     */
    @Query(value = """
            INSERT INTO food_reference AS f (canonical_name, display_name, kcal_per100, protein_per100, fat_per100,
                                             carbs_per100, source, trusted, times_used, user_corrected_count,
                                             last_model, created_at, updated_at)
            VALUES (:canonicalName, :displayName, :kcal, :protein, :fat, :carbs, :source, :trusted, 1, 0,
                    :model, now(), now())
            ON CONFLICT (canonical_name) DO UPDATE SET
                kcal_per100 = CASE WHEN excluded.trusted THEN excluded.kcal_per100 ELSE f.kcal_per100 END,
                protein_per100 = CASE WHEN excluded.trusted THEN excluded.protein_per100 ELSE f.protein_per100 END,
                fat_per100 = CASE WHEN excluded.trusted THEN excluded.fat_per100 ELSE f.fat_per100 END,
                carbs_per100 = CASE WHEN excluded.trusted THEN excluded.carbs_per100 ELSE f.carbs_per100 END,
                source = CASE WHEN excluded.trusted THEN excluded.source ELSE f.source END,
                trusted = f.trusted OR excluded.trusted,
                times_used = f.times_used + 1,
                last_model = excluded.last_model,
                updated_at = now()
            RETURNING id
            """, nativeQuery = true)
    Long upsert(
            String canonicalName,
            String displayName,
            BigDecimal kcal,
            BigDecimal protein,
            BigDecimal fat,
            BigDecimal carbs,
            String source,
            boolean trusted,
            String model);

    @Modifying
    @Query(value = """
            UPDATE food_reference
            SET user_corrected_count = user_corrected_count + 1, updated_at = now()
            WHERE canonical_name = :canonicalName
            """, nativeQuery = true)
    void incrementUserCorrected(String canonicalName);
}
