package org.platform.life_log.payload.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.platform.life_log.enums.PushPlatform;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:09
 */
public final class PushTokenDTO {

    private PushTokenDTO() {
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class SaveDTO {

        @NotBlank
        @Size(max = 512)
        private String token;

        @NotNull
        private PushPlatform platform;
    }
}
