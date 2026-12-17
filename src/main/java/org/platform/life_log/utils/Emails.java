package org.platform.life_log.utils;

import java.util.Locale;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
public final class Emails {

    private Emails() {
    }

    /** Email bazada va qidiruvda kichik harfda, bo'shliqsiz. */
    public static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
