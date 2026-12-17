package org.platform.life_log.payload.errors;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 20:45
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorDTO {

    private int status;
    private String code;
    private String message;
    private String path;
    private List<FieldErrorDTO> fieldErrors;
}
