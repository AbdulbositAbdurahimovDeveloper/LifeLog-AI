package org.platform.life_log.utils;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:12
 */
class NumberInputTest {

    @Test
    void numberInput_cases() {
        assertThat(NumberInput.parse("300")).hasValue(300);
        assertThat(NumberInput.parse("72,5")).hasValue(72.5);
        assertThat(NumberInput.parse(" 300 g ")).hasValue(300);
        assertThat(NumberInput.parse("300гр")).hasValue(300);
        assertThat(NumberInput.parse("1.5 KG")).hasValue(1.5);
        assertThat(NumberInput.parse("abc")).isEmpty();
        assertThat(NumberInput.parse("-5")).isEmpty();
        assertThat(NumberInput.parse("  ")).isEmpty();
        assertThat(NumberInput.parse(null)).isEmpty();
    }
}
