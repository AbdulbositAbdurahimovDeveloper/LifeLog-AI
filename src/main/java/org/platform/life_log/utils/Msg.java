package org.platform.life_log.utils;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
@Component
@RequiredArgsConstructor
public class Msg {

    private static final Locale UZ = Locale.forLanguageTag("uz");

    private final MessageSource messageSource;

    public String t(String key, Object... args) {
        return messageSource.getMessage(key, args, UZ);
    }
}
