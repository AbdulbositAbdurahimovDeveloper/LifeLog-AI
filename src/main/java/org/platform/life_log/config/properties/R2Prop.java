package org.platform.life_log.config.properties;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import java.util.stream.Stream;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 14:00
 */
@Validated
@ConfigurationProperties(prefix = "r2")
public record R2Prop(
        @NotBlank String endpoint,
        @NotBlank String accessKeyId,
        @NotBlank String secretAccessKey,
        @NotBlank String bucket) {

    private static final String NOT_SET =
            "R2_ACCOUNT_ID, R2_ACCESS_KEY_ID, R2_SECRET_ACCESS_KEY and R2_BUCKET must be set (see .env.example)";

    // Boot config'ni bog'lashda yechilmagan ${R2_...} ni xato bermay, matn sifatida qoldiradi:
    // @NotBlank buni ushlamaydi, shuning uchun alohida tekshiriladi
    @AssertTrue(message = NOT_SET)
    public boolean isResolved() {
        return Stream.of(endpoint, accessKeyId, secretAccessKey, bucket)
                .noneMatch(value -> value != null && value.contains("${"));
    }

    // Record'ning standart toString'i maxfiy kalitni ham chiqarib yuboradi
    @Override
    public String toString() {
        return "R2Prop[endpoint=" + endpoint + ", bucket=" + bucket + "]";
    }
}
