package org.platform.life_log.exception;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:00
 */
public class AiHttpException extends RuntimeException {

    private final int status;
    private final String code;
    private final boolean retryable;

    // message'ga kalit, sarlavha yoki so'rov tanasi hech qachon qo'yilmaydi
    public AiHttpException(int status, String code, boolean retryable, String message) {
        super(message);
        this.status = status;
        this.code = code;
        this.retryable = retryable;
    }

    /** Javob kelmagan bo'lsa 0. */
    public int status() {
        return status;
    }

    public String code() {
        return code;
    }

    public boolean retryable() {
        return retryable;
    }
}
