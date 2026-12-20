package org.platform.life_log.service;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AdminAuditLog;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AdminAction;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.response.PageDTO;
import org.platform.life_log.repository.AdminAuditLogRepository;
import org.platform.life_log.service.contract.AdminAuditService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/20/26 10:00
 */
@Service
@RequiredArgsConstructor
public class AdminAuditServiceImpl implements AdminAuditService {

    private final AdminAuditLogRepository repository;

    @Override
    @Transactional
    public void record(AppUser admin, Long targetUserId, AdminAction action, Map<String, Object> details) {
        AdminAuditLog entry = new AdminAuditLog();
        entry.setAdminId(admin.getId());
        entry.setTargetUserId(targetUserId);
        entry.setAction(action);
        entry.setDetails(details);
        repository.save(entry);
    }

    @Override
    @Transactional(readOnly = true)
    public PageDTO<AdminDTO.AuditDTO> page(long targetUserId, int page, int size) {
        Sort newestFirst = Sort.by(Sort.Direction.DESC, AdminAuditLog.Fields.createdAt, AdminAuditLog.Fields.id);
        Page<AdminAuditLog> entries = repository.findByTargetUserId(targetUserId, PageRequest.of(page, size, newestFirst));
        return new PageDTO<>(entries.getContent().stream()
                .map(e -> new AdminDTO.AuditDTO(e.getId(), e.getAdminId(), e.getAction(), e.getDetails(), e.getCreatedAt()))
                .toList(), entries);
    }
}
