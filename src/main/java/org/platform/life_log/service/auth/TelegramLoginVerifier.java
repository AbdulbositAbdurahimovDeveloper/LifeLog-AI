package org.platform.life_log.service.auth;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.payload.api.AuthDTO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Telegram Login Widget ma'lumotini tekshiradi: hash = HMAC-SHA256(SHA256(botToken), "key=value" qatorlari alifbo
 * tartibida, \n bilan). Eski ma'lumot va qayta ishlatilgan hash rad etiladi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
@Component
@RequiredArgsConstructor
public class TelegramLoginVerifier {

    private static final Duration MAX_AGE = Duration.ofMinutes(10);
    private static final Duration MAX_FUTURE_SKEW = Duration.ofMinutes(1);
    private static final String USED_PREFIX = "lifelog:tg-login:";

    private final AppProp appProp;
    private final StringRedisTemplate redis;
    private final Clock clock;

    /** Tekshiruvdan o'tsa Telegram ID'ni qaytaradi. */
    public long verify(AuthDTO.TelegramLoginDTO d) {
        String botToken = appProp.getTelegram().getBotToken();
        if (botToken == null || botToken.isBlank()) {
            throw new ErrorMessageException("TELEGRAM_NOT_CONFIGURED", HttpStatus.SERVICE_UNAVAILABLE);
        }
        Map<String, String> fields = new TreeMap<>();
        fields.put("id", String.valueOf(d.getId()));
        fields.put("auth_date", String.valueOf(d.getAuthDate()));
        put(fields, "first_name", d.getFirstName());
        put(fields, "last_name", d.getLastName());
        put(fields, "username", d.getUsername());
        put(fields, "photo_url", d.getPhotoUrl());
        StringBuilder check = new StringBuilder();
        fields.forEach((k, v) -> check.append(check.isEmpty() ? "" : "\n").append(k).append('=').append(v));

        String expected = hmac(sha256(botToken), check.toString());
        String given = d.getHash().toLowerCase(Locale.ROOT);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8))) {
            throw invalid();
        }
        Duration age = Duration.between(Instant.ofEpochSecond(d.getAuthDate()), Instant.now(clock));
        if (age.compareTo(MAX_AGE) > 0 || age.negated().compareTo(MAX_FUTURE_SKEW) > 0) {
            throw invalid();
        }
        if (!Boolean.TRUE.equals(redis.opsForValue().setIfAbsent(USED_PREFIX + given, "1", MAX_AGE.plus(MAX_FUTURE_SKEW)))) {
            throw invalid();
        }
        return d.getId();
    }

    private static void put(Map<String, String> fields, String key, String value) {
        if (value != null) {
            fields.put(key, value);
        }
    }

    private static byte[] sha256(String s) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hmac(byte[] key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ErrorMessageException invalid() {
        return new ErrorMessageException("INVALID_TELEGRAM_LOGIN", HttpStatus.UNAUTHORIZED);
    }
}
