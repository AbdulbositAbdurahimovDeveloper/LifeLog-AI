package org.platform.life_log.utils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.regex.Pattern;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
public final class NumberInput {

    private static final Pattern UNIT = Pattern.compile("\\s*(gramm|kkal|gr|kg|g|гр|кг|г)$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern NUMBER = Pattern.compile("\\d+(\\.\\d+)?");

    public static final int MIN_GRAMS = 1;
    public static final int MAX_GRAMS = 5000;

    private NumberInput() {
    }

    public static OptionalDouble parse(String raw) {
        if (raw == null) {
            return OptionalDouble.empty();
        }
        String value = UNIT.matcher(raw.trim().replace(',', '.')).replaceFirst("");
        return NUMBER.matcher(value).matches() ? OptionalDouble.of(Double.parseDouble(value)) : OptionalDouble.empty();
    }

    public static Optional<BigDecimal> grams(String raw) {
        OptionalDouble value = parse(raw);
        return value.isPresent() && value.getAsDouble() >= MIN_GRAMS && value.getAsDouble() <= MAX_GRAMS
                ? Optional.of(BigDecimal.valueOf(value.getAsDouble()))
                : Optional.empty();
    }
}
