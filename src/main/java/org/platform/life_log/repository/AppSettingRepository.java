package org.platform.life_log.repository;

import org.platform.life_log.entity.AppSetting;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 10:00
 */
public interface AppSettingRepository extends JpaRepository<AppSetting, String> {
}
