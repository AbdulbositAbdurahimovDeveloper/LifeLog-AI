package org.platform.life_log.exception;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
public class AiNotConfiguredException extends RuntimeException {

    public AiNotConfiguredException() {
        super("No active AI model is configured");
    }
}
