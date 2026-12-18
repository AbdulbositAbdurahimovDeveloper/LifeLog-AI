package org.platform.life_log.service.auth;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.exception.RateLimitedException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis'da qayd etiladigan oddiy "oyna" cheklovchi: oyna birinchi urinishda boshlanadi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 21:30
 */
@Component
@RequiredArgsConstructor
public class RateLimiter {

    private static final String PREFIX = "lifelog:rl:";

    private final StringRedisTemplate redis;

    /** Oyna ichida max'dan ko'p urinish bo'lsa RateLimitedException. */
    public void hit(String key, int max, Duration window) {
        String redisKey = PREFIX + key;
        Long count = redis.opsForValue().increment(redisKey);
        if (count != null && count == 1) {
            redis.expire(redisKey, window);
        }
        if (count != null && count > max) {
            Long ttl = redis.getExpire(redisKey);
            throw new RateLimitedException(ttl == null || ttl < 1 ? window.toSeconds() : ttl);
        }
    }
}
