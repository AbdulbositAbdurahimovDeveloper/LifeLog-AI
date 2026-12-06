package org.platform.life_log.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.service.contract.DailyLimitService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
@Service
@RequiredArgsConstructor
public class DailyLimitServiceImpl implements DailyLimitService {

    private static final String KEY_PREFIX = "lifelog:ai-limit:";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");
    // foydalanuvchi vaqt zonasi tufayli kalit ikki sutkadan keyin ham o'chib ketishi kerak
    private static final Duration TTL = Duration.ofSeconds(172800);

    private final StringRedisTemplate redis;
    private final AppProp appProp;
    private final Clock clock;

    @Override
    public boolean tryConsume(AppUser user) {
        if (user.getRole() == Role.ADMIN) {
            return true;
        }
        String key = keyOf(user);
        Long count = redis.opsForValue().increment(key);
        redis.expire(key, TTL);
        return count != null && count <= limitOf(user);
    }

    @Override
    public int remaining(AppUser user) {
        if (user.getRole() == Role.ADMIN) {
            return Integer.MAX_VALUE;
        }
        String current = redis.opsForValue().get(keyOf(user));
        long used = current == null ? 0 : Long.parseLong(current);
        return (int) Math.max(0, limitOf(user) - used);
    }

    private int limitOf(AppUser user) {
        return user.getDailyAiLimit() != null ? user.getDailyAiLimit() : appProp.getAi().getDailyLimitPerUser();
    }

    private String keyOf(AppUser user) {
        LocalDate today = LocalDate.now(clock.withZone(ZoneId.of(user.getTimezone())));
        return KEY_PREFIX + user.getId() + ":" + today.format(DAY);
    }
}
