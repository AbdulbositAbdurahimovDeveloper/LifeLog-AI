package org.platform.life_log.utils;

import java.util.OptionalDouble;
import java.util.regex.Pattern;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
public final class NumberInput {

    private static final Pattern UNIT = Pattern.compile("\\s*(gramm|kkal|gr|kg|g|гр|кг|г)$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern NUMBER = Pattern.compile("\\d+(\\.\\d+)?");

    private NumberInput() {
    }

    public static OptionalDouble parse(String raw) {
        if (raw == null) {
            return OptionalDouble.empty();
        }
        String value = UNIT.matcher(raw.trim().replace(',', '.')).replaceFirst("");
        return NUMBER.matcher(value).matches() ? OptionalDouble.of(Double.parseDouble(value)) : OptionalDouble.empty();
    }
}
