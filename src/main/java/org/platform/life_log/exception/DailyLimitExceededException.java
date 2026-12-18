package org.platform.life_log.exception;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
public class DailyLimitExceededException extends RuntimeException {

    public enum Reason { USER, FREE_POOL }

    private final Reason reason;

    public DailyLimitExceededException(Long userId, Reason reason) {
        super("Daily AI token limit exceeded. userId=" + userId + ", reason=" + reason);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }
}
