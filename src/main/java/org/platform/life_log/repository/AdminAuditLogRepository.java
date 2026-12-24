package org.platform.life_log.repository;

import org.platform.life_log.entity.AdminAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Created by: Abdulbosit
 * DateTime: 12/20/26 10:00
 */
public interface AdminAuditLogRepository extends MyJpaRepository<AdminAuditLog, Long> {

    Page<AdminAuditLog> findByTargetUserId(Long targetUserId, Pageable pageable);
}
