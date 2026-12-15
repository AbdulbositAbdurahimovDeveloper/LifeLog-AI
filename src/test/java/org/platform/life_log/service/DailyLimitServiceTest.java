package org.platform.life_log.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.exception.DailyLimitExceededException;
import org.platform.life_log.exception.DailyLimitExceededException.Reason;
import org.platform.life_log.service.contract.AppSettingService;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.support.AbstractIntegrationTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:40
 */
class DailyLimitServiceTest extends AbstractIntegrationTest {

    @Autowired
    DailyLimitService limits;

    @Autowired
    PlanService plans;

    @Autowired
    AppSettingService settings;

    @Autowired
    StringRedisTemplate redis;

    @BeforeEach
    void reset() {
        redis.delete(redis.keys("lifelog:ai-*"));
    }

    private AppUser user(long id, Role role, Integer personalLimit) {
        AppUser user = new AppUser();
        user.setId(id);
        user.setRole(role);
        user.setDailyAiLimit(personalLimit);
        user.setPlan(plans.free());
        return user;
    }

    @Test
    void freeUser_blockedAtPlanLimit_adminUnlimited_personalLimitOverrides() {
        AppUser regular = user(100L, Role.USER, null);
        limits.addUsage(regular, plans.dailyTokenLimit(regular) - 1);
        assertThatCode(() -> limits.requireBudget(regular)).doesNotThrowAnyException();
        limits.addUsage(regular, 1);
        assertThatThrownBy(() -> limits.requireBudget(regular))
                .isInstanceOfSatisfying(DailyLimitExceededException.class, e -> assertThat(e.reason()).isEqualTo(Reason.USER));

        AppUser admin = user(1L, Role.ADMIN, null);
        limits.addUsage(admin, 1_000_000);
        assertThatCode(() -> limits.requireBudget(admin)).doesNotThrowAnyException();

        AppUser personal = user(101L, Role.USER, 5);
        limits.addUsage(personal, 5);
        assertThatThrownBy(() -> limits.requireBudget(personal)).isInstanceOf(DailyLimitExceededException.class);
    }

    @Test
    void freePool_blocksFreeUsers_withPoolReason_adminNotCounted() {
        long pool = settings.freePoolDailyTokens();
        AppUser a = user(200L, Role.USER, 100_000_000);
        limits.addUsage(a, (int) pool);
        AppUser b = user(201L, Role.USER, 100_000_000);
        assertThatThrownBy(() -> limits.requireBudget(b))
                .isInstanceOfSatisfying(DailyLimitExceededException.class, e -> assertThat(e.reason()).isEqualTo(Reason.FREE_POOL));

        redis.delete(redis.keys("lifelog:ai-pool:*"));
        limits.addUsage(user(1L, Role.ADMIN, null), 5000);
        assertThat(limits.poolUsedToday()).isZero();
    }
}
