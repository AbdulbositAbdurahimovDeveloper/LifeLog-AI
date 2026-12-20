package org.platform.life_log.service.auth;

import java.net.URLDecoder;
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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Telegram Mini App initData'ni tekshiradi (Login Widget'dan farqli): secret = HMAC_SHA256("WebAppData", botToken),
 * hash va signature'dan boshqa maydonlar alifbo tartibida "key=value" qatorlari, \n bilan.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/19/26 18:00
 */
@Component
@RequiredArgsConstructor
public class TelegramWebAppVerifier {

    private static final Duration MAX_AGE = Duration.ofHours(24);
    private static final Duration MAX_FUTURE_SKEW = Duration.ofMinutes(1);

    public record WebAppUser(long id, String firstName, String lastName, String username, String languageCode) {
    }

    private final AppProp appProp;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public WebAppUser verify(String initData) {
        String botToken = appProp.getTelegram().getBotToken();
        if (botToken == null || botToken.isBlank()) {
            throw new ErrorMessageException("TELEGRAM_NOT_CONFIGURED", HttpStatus.SERVICE_UNAVAILABLE);
        }
        Map<String, String> fields = parse(initData);
        String given = fields.remove("hash");
        if (given == null) {
            throw invalid();
        }
        byte[] secret = hmac("WebAppData".getBytes(StandardCharsets.UTF_8), botToken.getBytes(StandardCharsets.UTF_8));
        // Telegram hujjati: hash'dan boshqa hamma maydon (signature ham) data_check_string'ga kiradi.
        // Eski/boshqa kutubxonalar signature'ni chiqarib hisoblaydi, shuning uchun ikkalasi ham qabul qilinadi
        // (har ikkisi uchun bot tokeni kerak, xavfsizlik pasaymaydi).
        boolean ok = matches(secret, fields, given);
        if (!ok && fields.containsKey("signature")) {
            Map<String, String> withoutSignature = new TreeMap<>(fields);
            withoutSignature.remove("signature");
            ok = matches(secret, withoutSignature, given);
        }
        if (!ok) {
            throw invalid();
        }
        long authDate;
        try {
            authDate = Long.parseLong(fields.getOrDefault("auth_date", ""));
        } catch (NumberFormatException e) {
            throw invalid();
        }
        Duration age = Duration.between(Instant.ofEpochSecond(authDate), Instant.now(clock));
        if (age.compareTo(MAX_AGE) > 0 || age.negated().compareTo(MAX_FUTURE_SKEW) > 0) {
            throw invalid();
        }
        return user(fields.get("user"));
    }

    private static boolean matches(byte[] secret, Map<String, String> fields, String given) {
        StringBuilder check = new StringBuilder();
        fields.forEach((k, v) -> check.append(check.isEmpty() ? "" : "\n").append(k).append('=').append(v));
        String expected = hex(hmac(secret, check.toString().getBytes(StandardCharsets.UTF_8)));
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                given.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
    }

    private WebAppUser user(String json) {
        if (json == null) {
            throw invalid();
        }
        try {
            Map<?, ?> u = jsonMapper.readValue(json, Map.class);
            if (!(u.get("id") instanceof Number id)) {
                throw invalid();
            }
            return new WebAppUser(id.longValue(), str(u.get("first_name")), str(u.get("last_name")),
                    str(u.get("username")), str(u.get("language_code")));
        } catch (ErrorMessageException e) {
            throw e;
        } catch (Exception e) {
            throw invalid();
        }
    }

    private static String str(Object o) {
        return o instanceof String s ? s : null;
    }

    private static Map<String, String> parse(String initData) {
        Map<String, String> fields = new TreeMap<>();
        for (String pair : initData.split("&")) {
            int eq = pair.indexOf('=');
            if (eq <= 0) {
                throw invalid();
            }
            String key = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
            String value = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            if (fields.put(key, value) != null) {
                throw invalid();
            }
        }
        return fields;
    }

    private static byte[] hmac(byte[] key, byte[] data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String hex(byte[] b) {
        return HexFormat.of().formatHex(b);
    }

    private static ErrorMessageException invalid() {
        return new ErrorMessageException("INVALID_TELEGRAM_LOGIN", HttpStatus.UNAUTHORIZED);
    }
}
