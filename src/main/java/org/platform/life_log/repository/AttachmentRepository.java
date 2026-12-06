package org.platform.life_log.repository;

import java.util.List;
import java.util.Optional;
import org.platform.life_log.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:50
 */
public interface AttachmentRepository extends JpaRepository<Attachment, Long> {

    @Modifying
    @Query(value = """
            insert into meal_attachment (meal_id, attachment_id, position)
            values (:mealId, :attachmentId, :position)
            """, nativeQuery = true)
    void link(
            @Param("mealId") long mealId,
            @Param("attachmentId") long attachmentId,
            @Param("position") int position);

    @Query(value = """
            select a.*
            from attachment a
            join meal_attachment ma on ma.attachment_id = a.id
            where ma.meal_id = :mealId
            order by ma.position
            limit 1
            """, nativeQuery = true)
    Optional<Attachment> findFirstByMealId(@Param("mealId") long mealId);

    @Query(value = """
            select a.*
            from attachment a
            join meal_attachment ma on ma.attachment_id = a.id
            where ma.meal_id = :mealId
            order by ma.position
            """, nativeQuery = true)
    List<Attachment> findAllByMealId(@Param("mealId") long mealId);
}
