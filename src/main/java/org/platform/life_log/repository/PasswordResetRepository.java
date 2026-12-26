package org.platform.life_log.repository;

import java.util.Optional;
import org.platform.life_log.entity.PasswordReset;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/25/26 12:00
 */
public interface PasswordResetRepository extends MyJpaRepository<PasswordReset, Long> {

    Optional<PasswordReset> findFirstByUserIdOrderByIdDesc(Long userId);

    // atomik: parallel so'rovlar urinishlar chegarasidan oshib keta olmaydi (0 qator — urinishlar tugagan)
    @Modifying
    @Query("update PasswordReset r set r.attempts = r.attempts + 1 where r.id = :id and r.attempts < :max")
    int addAttempt(@Param("id") Long id, @Param("max") int max);

    // atomik: bitta kod ikki marta ishlamaydi (0 qator — allaqachon ishlatilgan)
    @Modifying
    @Query("delete from PasswordReset r where r.id = :id")
    int consume(@Param("id") Long id);

    // Yuborish tranzaksiyasiz ishlaydi (SMTP), shuning uchun shu yerda
    @Transactional
    @Modifying
    @Query("delete from PasswordReset r where r.user.id = :userId and r.id < :id")
    void deleteOlder(@Param("userId") Long userId, @Param("id") Long id);
}
