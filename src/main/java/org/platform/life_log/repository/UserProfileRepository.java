package org.platform.life_log.repository;

import java.util.Optional;
import org.platform.life_log.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Created by: Abdulbosit
 * DateTime: 12/8/26 10:00
 */
public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    Optional<UserProfile> findByUserId(Long userId);
}
