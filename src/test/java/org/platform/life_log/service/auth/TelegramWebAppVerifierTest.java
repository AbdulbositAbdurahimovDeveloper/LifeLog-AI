package org.platform.life_log.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.exception.ErrorMessageException;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.json.JsonMapper;

class TelegramWebAppVerifierTest {

    private static final String BOT_TOKEN = "123456:TEST-bot-token";
    private static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");
    private static final String USER = "{\"id\":42,\"first_name\":\"Ali Valiyev\",\"username\":\"ali\",\"language_code\":\"uz\"}";

    private TelegramWebAppVerifier verifier;

    @BeforeEach
    void setUp() {
        AppProp prop = new AppProp();
        prop.getTelegram().setBotToken(BOT_TOKEN);
        verifier = new TelegramWebAppVerifier(prop, JsonMapper.builder().build(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void validInitDataPasses() {
        TelegramWebAppVerifier.WebAppUser u = verifier.verify(signed(NOW.getEpochSecond(), USER, true));
        assertThat(u.id()).isEqualTo(42L);
        assertThat(u.firstName()).isEqualTo("Ali Valiyev");
        assertThat(u.username()).isEqualTo("ali");
    }

    @Test
    void signatureIncludedInHashIsAccepted() {
        // Telegram hujjati: signature ham data_check_string'ga kiradi
        assertThat(verifier.verify(signedWithSignature(NOW.getEpochSecond())).id()).isEqualTo(42L);
    }

    @Test
    void signatureExcludedFromHashIsAccepted() {
        assertThat(verifier.verify(signed(NOW.getEpochSecond(), USER, true) + "&signature=abc").id()).isEqualTo(42L);
    }

    @Test
    void wrongHashIsRejected() {
        String data = signed(NOW.getEpochSecond(), USER, true).replaceAll("hash=[0-9a-f]{64}", "hash=" + "0".repeat(64));
        assertUnauthorized(data);
    }

    @Test
    void tamperedUserIsRejected() {
        String data = signed(NOW.getEpochSecond(), USER, true);
        assertUnauthorized(data.replace(enc("\"id\":42"), enc("\"id\":43")));
    }

    @Test
    void staleAuthDateIsRejected() {
        assertUnauthorized(signed(NOW.minusSeconds(25 * 3600).getEpochSecond(), USER, true));
    }

    @Test
    void loginWidgetStyleSigningIsRejected() {
        // Login Widget algoritmi (SHA256(token) kalit) bilan imzolangan ma'lumot Mini App'da o'tmasligi kerak
        assertUnauthorized(signed(NOW.getEpochSecond(), USER, false));
    }

    private void assertUnauthorized(String data) {
        assertThatThrownBy(() -> verifier.verify(data))
                .isInstanceOfSatisfying(ErrorMessageException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String signed(long authDate, String user, boolean webApp) {
        String check = "auth_date=" + authDate + "\nuser=" + user;
        try {
            byte[] key = webApp
                    ? hmac("WebAppData".getBytes(StandardCharsets.UTF_8), BOT_TOKEN.getBytes(StandardCharsets.UTF_8))
                    : java.security.MessageDigest.getInstance("SHA-256").digest(BOT_TOKEN.getBytes(StandardCharsets.UTF_8));
            String hash = HexFormat.of().formatHex(hmac(key, check.getBytes(StandardCharsets.UTF_8)));
            return "auth_date=" + authDate + "&user=" + enc(user) + "&hash=" + hash;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String signedWithSignature(long authDate) {
        String check = "auth_date=" + authDate + "\nsignature=abc_DEF-123\nuser=" + USER;
        try {
            byte[] key = hmac("WebAppData".getBytes(StandardCharsets.UTF_8), BOT_TOKEN.getBytes(StandardCharsets.UTF_8));
            String hash = HexFormat.of().formatHex(hmac(key, check.getBytes(StandardCharsets.UTF_8)));
            return "auth_date=" + authDate + "&signature=abc_DEF-123&user=" + enc(USER) + "&hash=" + hash;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] hmac(byte[] key, byte[] data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(key, "HmacSHA256"));
        return mac.doFinal(data);
    }
}
