package org.platform.life_log.exception;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 20:30
 */
public class NotFoodException extends RuntimeException {

    public NotFoodException() {
        super("AI did not recognize any food");
    }
}
