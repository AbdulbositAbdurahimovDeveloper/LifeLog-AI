package org.platform.life_log.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.service.contract.DailyLimitService;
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
    StringRedisTemplate redis;

    @BeforeEach
    void reset() {
        redis.delete(redis.keys("lifelog:ai-limit:*"));
    }

    private static AppUser user(long id, Role role, Integer personalLimit) {
        AppUser user = new AppUser();
        user.setId(id);
        user.setRole(role);
        user.setDailyAiLimit(personalLimit);
        return user;
    }

    @Test
    void user_blockedAfter50_adminUnlimited_personalLimitOverrides() {
        AppUser regular = user(100L, Role.USER, null);
        for (int i = 0; i < 50; i++) {
            assertThat(limits.tryConsume(regular)).isTrue();
        }
        assertThat(limits.remaining(regular)).isZero();
        assertThat(limits.tryConsume(regular)).isFalse();

        AppUser admin = user(1L, Role.ADMIN, null);
        for (int i = 0; i < 60; i++) {
            assertThat(limits.tryConsume(admin)).isTrue();
        }
        assertThat(limits.remaining(admin)).isEqualTo(Integer.MAX_VALUE);

        AppUser personal = user(101L, Role.USER, 2);
        assertThat(limits.tryConsume(personal)).isTrue();
        assertThat(limits.remaining(personal)).isEqualTo(1);
        assertThat(limits.tryConsume(personal)).isTrue();
        assertThat(limits.tryConsume(personal)).isFalse();
        assertThat(redis.keys("lifelog:ai-limit:1:*")).isEmpty();
    }
}
