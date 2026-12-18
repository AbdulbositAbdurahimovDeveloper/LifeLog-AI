package org.platform.life_log.utils;

import java.time.DateTimeException;
import java.time.ZoneId;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 19:30
 */
public final class ProfileLimits {

    public static final int MIN_AGE = 5;
    public static final int MAX_AGE = 100;
    public static final int MIN_HEIGHT = 100;
    public static final int MAX_HEIGHT = 250;
    public static final int MIN_WEIGHT = 25;
    public static final int MAX_WEIGHT = 300;
    public static final int MIN_TARGET = 800;
    public static final int MAX_TARGET = 6000;
    public static final int MAX_ZONE_LENGTH = 64;

    private ProfileLimits() {
    }

    public static String zone(String raw) {
        String text = raw.trim();
        if (text.length() > MAX_ZONE_LENGTH) {
            throw new DateTimeException("too long");
        }
        return ZoneId.of(text).getId();
    }
}
