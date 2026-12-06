package org.platform.life_log.repository;

import jakarta.persistence.EntityNotFoundException;
import org.platform.life_log.entity.AiSettings;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:00
 */
public interface AiSettingsRepository extends JpaRepository<AiSettings, Long> {

    default AiSettings findByIdOrThrow(Long id) {
        return findById(id).orElseThrow(() -> new EntityNotFoundException("AI settings not found. id=" + id));
    }
}
