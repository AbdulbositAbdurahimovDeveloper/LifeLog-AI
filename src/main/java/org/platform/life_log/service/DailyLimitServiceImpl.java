package org.platform.life_log.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.exception.DailyLimitExceededException;
import org.platform.life_log.exception.DailyLimitExceededException.Reason;
import org.platform.life_log.service.contract.AppSettingService;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.contract.PlanService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
@Service
@RequiredArgsConstructor
public class DailyLimitServiceImpl implements DailyLimitService {

    private static final String USER_KEY = "lifelog:ai-tokens:";
    private static final String POOL_KEY = "lifelog:ai-pool:";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");
    // Odamning o'z zonasi emas: zonani almashtirib yangi kun (yangi limit) ochib bo'lmasin
    private static final ZoneId ZONE = ZoneId.of("Asia/Tashkent");
    private static final Duration TTL = Duration.ofSeconds(172800);

    private final StringRedisTemplate redis;
    private final PlanService planService;
    private final AppSettingService settings;
    private final Clock clock;

    @Override
    public void requireBudget(AppUser u) {
        if (u.getRole() == Role.ADMIN) {
            return;
        }
        if (usedToday(u) >= planService.dailyTokenLimit(u)) {
            throw new DailyLimitExceededException(u.getId(), Reason.USER);
        }
        if (planService.isFree(u) && poolUsedToday() >= settings.freePoolDailyTokens()) {
            throw new DailyLimitExceededException(u.getId(), Reason.FREE_POOL);
        }
    }

    @Override
    public void addUsage(AppUser u, int tokens) {
        if (tokens <= 0) {
            return;
        }
        add(userKey(u), tokens);
        if (u.getRole() != Role.ADMIN && planService.isFree(u)) {
            add(poolKey(), tokens);
        }
    }

    @Override
    public long usedToday(AppUser u) {
        return read(userKey(u));
    }

    @Override
    public long poolUsedToday() {
        return read(poolKey());
    }

    private void add(String key, int tokens) {
        redis.opsForValue().increment(key, tokens);
        redis.expire(key, TTL);
    }

    private long read(String key) {
        String value = redis.opsForValue().get(key);
        return value == null ? 0 : Long.parseLong(value);
    }

    private String userKey(AppUser u) {
        return USER_KEY + u.getId() + ":" + today();
    }

    private String poolKey() {
        return POOL_KEY + today();
    }

    private String today() {
        return LocalDate.now(clock.withZone(ZONE)).format(DAY);
    }
}
