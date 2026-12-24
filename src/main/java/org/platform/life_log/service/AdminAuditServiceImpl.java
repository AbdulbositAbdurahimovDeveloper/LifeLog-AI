package org.platform.life_log.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AdminAuditLog;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AdminAction;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.response.PageDTO;
import org.platform.life_log.repository.AdminAuditLogRepository;
import org.platform.life_log.repository.AppUserRepository;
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
    private final AppUserRepository userRepository;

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
    public PageDTO<AdminDTO.AuditDTO> page(Long targetUserId, int page, int size) {
        Sort newestFirst = Sort.by(Sort.Direction.DESC, AdminAuditLog.Fields.createdAt, AdminAuditLog.Fields.id);
        PageRequest request = PageRequest.of(page, size, newestFirst);
        Page<AdminAuditLog> entries = targetUserId == null
                ? repository.findAll(request)
                : repository.findByTargetUserId(targetUserId, request);
        Map<Long, String> names = names(entries.getContent());
        return new PageDTO<>(entries.getContent().stream()
                .map(e -> new AdminDTO.AuditDTO(
                        e.getId(),
                        e.getAdminId(),
                        names.get(e.getAdminId()),
                        e.getTargetUserId(),
                        names.get(e.getTargetUserId()),
                        e.getAction(),
                        e.getDetails(),
                        e.getCreatedAt()))
                .toList(), entries);
    }

    private Map<Long, String> names(List<AdminAuditLog> entries) {
        Set<Long> ids = entries.stream()
                .flatMap(e -> Stream.of(e.getAdminId(), e.getTargetUserId()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> names = new HashMap<>();
        userRepository.findAllById(ids).forEach(u -> names.put(u.getId(), name(u)));
        return names;
    }

    private String name(AppUser u) {
        String full = Stream.of(u.getFirstName(), u.getLastName())
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" "));
        if (!full.isBlank()) {
            return full;
        }
        return u.getUsername() != null ? "@" + u.getUsername() : u.getEmail();
    }
}
