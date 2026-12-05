package org.platform.life_log.service.telegram.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:10
 */
class CallbackDataTest {

    @Test
    void callbackData_roundTrip() {
        String raw = CallbackData.of("m", "y", 5).encode();

        CallbackData data = CallbackData.parse(raw);

        assertThat(raw).isEqualTo("m:y:5");
        assertThat(data.prefix()).isEqualTo("m");
        assertThat(data.arg(0)).isEqualTo("y");
        assertThat(data.longArg(1)).isEqualTo(5);
        assertThat(data.intArg(1)).isEqualTo(5);
    }

    @Test
    void callbackData_over64Bytes_throws() {
        CallbackData data = CallbackData.of("m", "x".repeat(64));

        assertThatThrownBy(data::encode).isInstanceOf(IllegalArgumentException.class);
    }
}
