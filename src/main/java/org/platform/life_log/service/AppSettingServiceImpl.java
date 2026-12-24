package org.platform.life_log.service;

import java.time.Clock;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppSetting;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AdminAction;
import org.platform.life_log.repository.AppSettingRepository;
import org.platform.life_log.service.contract.AdminAuditService;
import org.platform.life_log.service.contract.AppSettingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 10:20
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppSettingServiceImpl implements AppSettingService {

    private static final String FREE_POOL = "free_pool_daily_tokens";

    private final AppSettingRepository repository;
    private final AdminAuditService audit;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public long freePoolDailyTokens() {
        return repository.findById(FREE_POOL)
                .map(s -> Long.parseLong(s.getValue()))
                .orElseThrow(() -> new IllegalStateException("Setting " + FREE_POOL + " is missing"));
    }

    @Override
    @Transactional
    public void setFreePoolDailyTokens(long tokens, AppUser admin) {
        AppSetting setting = repository.findById(FREE_POOL)
                .orElseThrow(() -> new IllegalStateException("Setting " + FREE_POOL + " is missing"));
        long from = Long.parseLong(setting.getValue());
        if (from == tokens) {
            return;
        }
        setting.setValue(Long.toString(tokens));
        setting.setUpdatedAt(clock.instant());
        repository.save(setting);
        audit.record(admin, null, AdminAction.FREE_POOL_CHANGED, Map.of("from", from, "to", tokens));
        log.info("Free pool changed. tokens={}, adminId={}", tokens, admin.getId());
    }
}
