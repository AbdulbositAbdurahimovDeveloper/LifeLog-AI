package org.platform.life_log.exception;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
public class DailyLimitExceededException extends RuntimeException {

    public DailyLimitExceededException(Long userId) {
        super("Daily AI limit exceeded. userId=" + userId);
    }
}
