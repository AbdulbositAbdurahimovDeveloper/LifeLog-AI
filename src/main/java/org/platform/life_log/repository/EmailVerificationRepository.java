package org.platform.life_log.repository;

import java.util.Optional;
import org.platform.life_log.entity.EmailVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/23/26 12:00
 */
public interface EmailVerificationRepository extends JpaRepository<EmailVerification, Long> {

    Optional<EmailVerification> findFirstByUserIdOrderByIdDesc(Long userId);

    Optional<EmailVerification> findByTokenHash(String tokenHash);

    // atomik: parallel so'rovlar urinishlar chegarasidan oshib keta olmaydi (0 qator — urinishlar tugagan)
    @Modifying
    @Query("update EmailVerification v set v.attempts = v.attempts + 1 where v.id = :id and v.attempts < :max")
    int addAttempt(@Param("id") Long id, @Param("max") int max);

    // atomik: bitta kod ikki marta ishlamaydi (0 qator — allaqachon ishlatilgan)
    @Modifying
    @Query("delete from EmailVerification v where v.id = :id")
    int consume(@Param("id") Long id);

    // Yuborish tranzaksiyasiz ishlaydi (SMTP), shuning uchun shu yerda
    @Transactional
    @Modifying
    @Query("delete from EmailVerification v where v.user.id = :userId and v.id < :id")
    void deleteOlder(@Param("userId") Long userId, @Param("id") Long id);
}
