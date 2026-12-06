package org.platform.life_log.utils;

import java.util.Locale;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 10:00
 */
public final class Numbers {

    private Numbers() {
    }

    /** 1240 -> "1 240" (oddiy bo'shliq bilan). */
    public static String group(long value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', ' ');
    }
}
