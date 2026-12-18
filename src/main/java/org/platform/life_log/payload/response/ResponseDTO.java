package org.platform.life_log.payload.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.platform.life_log.payload.errors.ErrorDTO;

/**
 * Barcha API javoblari uchun yagona konvert: muvaffaqiyatda data, xatoda error.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 20:45
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PRIVATE)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ResponseDTO<T> {

    private boolean success;
    private T data;
    private ErrorDTO error;

    public static <T> ResponseDTO<T> success(T data) {
        ResponseDTO<T> response = new ResponseDTO<>();
        response.success = true;
        response.data = data;
        return response;
    }

    public static <T> ResponseDTO<T> error(ErrorDTO error) {
        ResponseDTO<T> response = new ResponseDTO<>();
        response.success = false;
        response.error = error;
        return response;
    }
}
