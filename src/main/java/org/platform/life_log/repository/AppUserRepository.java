package org.platform.life_log.repository;

import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 18:20
 */
public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByTelegramId(Long telegramId);

    @Query("""
            select u from AppUser u
            where u.role = :role
            order by u.createdAt
            """)
    List<AppUser> findAllByRole(@Param("role") Role role);

    long countByRole(Role role);

    default AppUser findByIdOrThrow(Long id) {
        return findById(id).orElseThrow(() -> new EntityNotFoundException("User not found. id=" + id));
    }
}
