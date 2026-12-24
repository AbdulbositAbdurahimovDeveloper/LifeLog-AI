package org.platform.life_log.service;

import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Plan;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.repository.PlanRepository;
import org.platform.life_log.service.contract.PlanService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 10:20
 */
@Service
@RequiredArgsConstructor
public class PlanServiceImpl implements PlanService {

    private final PlanRepository planRepository;
    private final AppUserRepository userRepository;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Plan free() {
        return planRepository.findByCode(Plan.FREE)
                .orElseThrow(() -> new IllegalStateException("Plan FREE is missing"));
    }

    @Override
    public Plan effective(AppUser u) {
        Instant expires = u.getPlanExpiresAt();
        if (expires != null && !expires.isAfter(clock.instant())) {
            return free();
        }
        return u.getPlan();
    }

    @Override
    public boolean isFree(AppUser u) {
        return Plan.FREE.equals(effective(u).getCode());
    }

    @Override
    public int dailyTokenLimit(AppUser u) {
        return u.getDailyAiLimit() != null ? u.getDailyAiLimit() : effective(u).getDailyTokenLimit();
    }

    @Override
    public int maxPhotosPerMessage(AppUser u) {
        // kamida 1 ta: 0 yozilgan tarif rasmsiz bo'sh tahlilga olib kelmasin
        return Math.max(1, effective(u).getMaxPhotosPerMessage());
    }

    @Override
    @Transactional
    public void assign(long userId, String planCode, Instant expiresAt) {
        Plan plan = planRepository.findByCode(planCode)
                .filter(Plan::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Unknown or inactive plan: " + planCode));
        AppUser user = userRepository.findByIdOrElseThrow(userId);
        user.setPlan(plan);
        user.setPlanExpiresAt(expiresAt);
        userRepository.save(user);
    }
}
