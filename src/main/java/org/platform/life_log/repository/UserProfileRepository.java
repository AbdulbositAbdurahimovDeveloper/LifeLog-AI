package org.platform.life_log.repository;

import java.util.Optional;
import org.platform.life_log.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/**
 * Created by: Abdulbosit
 * DateTime: 12/8/26 10:00
 */
public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    Optional<UserProfile> findByUserId(Long userId);

    /** Bo'sh profil; parallel so'rov allaqachon yaratgan bo'lsa hech narsa qilmaydi. */
    @Modifying
    @Query(value = """
            INSERT INTO user_profile (user_id, target_manual, onboarding_completed, created_at, updated_at)
            VALUES (:userId, false, false, now(), now())
            ON CONFLICT (user_id) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(Long userId);
}
