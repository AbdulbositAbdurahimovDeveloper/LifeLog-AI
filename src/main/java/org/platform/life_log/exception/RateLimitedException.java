package org.platform.life_log.exception;

import lombok.Getter;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 20:45
 */
@Getter
public class RateLimitedException extends RuntimeException {

    private final long retryAfterSeconds;

    public RateLimitedException(long retryAfterSeconds) {
        super("Rate limit exceeded");
        this.retryAfterSeconds = retryAfterSeconds;
    }
}
