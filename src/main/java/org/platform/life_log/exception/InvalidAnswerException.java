package org.platform.life_log.exception;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 20:10
 */
public class InvalidAnswerException extends RuntimeException {

    public InvalidAnswerException() {
        super("Answer is not valid for the question");
    }
}
