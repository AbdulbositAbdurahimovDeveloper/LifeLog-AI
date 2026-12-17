package org.platform.life_log.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Web API xatosi: code — mashinaga o'qiladigan kod, xabar matni "api.error." + code kaliti bilan messages'dan olinadi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 20:45
 */
@Getter
public class ErrorMessageException extends RuntimeException {

    private final String code;
    private final HttpStatus status;
    private final transient Object[] args;

    public ErrorMessageException(String code, HttpStatus status, Object... args) {
        super(code);
        this.code = code;
        this.status = status;
        this.args = args;
    }
}
