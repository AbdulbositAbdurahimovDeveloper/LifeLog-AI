package org.platform.life_log.service.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.payload.api.AuthDTO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;

class TelegramLoginVerifierTest {

    private static final String BOT_TOKEN = "123456:TEST-bot-token";
    private static final Instant NOW = Instant.parse("2026-12-19T10:00:00Z");

    private TelegramLoginVerifier verifier;
    private ValueOperations<String, String> ops;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        AppProp prop = new AppProp();
        prop.getTelegram().setBotToken(BOT_TOKEN);
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        ops = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(ops);
        when(ops.setIfAbsent(anyString(), any(), any(Duration.class))).thenReturn(true);
        verifier = new TelegramLoginVerifier(prop, redis, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void validHashPasses() {
        assertThat(verifier.verify(signed(NOW.getEpochSecond()))).isEqualTo(42L);
    }

    @Test
    void wrongHashIsRejected() {
        AuthDTO.TelegramLoginDTO dto = signed(NOW.getEpochSecond());
        dto.setHash("0".repeat(64));
        assertUnauthorized(dto);
    }

    @Test
    void tamperedFieldIsRejected() {
        AuthDTO.TelegramLoginDTO dto = signed(NOW.getEpochSecond());
        dto.setFirstName("Hacker");
        assertUnauthorized(dto);
    }

    @Test
    void staleAuthDateIsRejected() {
        assertUnauthorized(signed(NOW.minusSeconds(11 * 60).getEpochSecond()));
    }

    @Test
    void replayedHashIsRejected() {
        when(ops.setIfAbsent(anyString(), any(), any(Duration.class))).thenReturn(false);
        assertUnauthorized(signed(NOW.getEpochSecond()));
    }

    private void assertUnauthorized(AuthDTO.TelegramLoginDTO dto) {
        assertThatThrownBy(() -> verifier.verify(dto))
                .isInstanceOfSatisfying(ErrorMessageException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    // Telegram hujjatidagi algoritm bo'yicha mustaqil imzolash
    private static AuthDTO.TelegramLoginDTO signed(long authDate) {
        AuthDTO.TelegramLoginDTO dto = new AuthDTO.TelegramLoginDTO();
        dto.setId(42L);
        dto.setFirstName("Ali");
        dto.setUsername("ali");
        dto.setAuthDate(authDate);
        String check = "auth_date=" + authDate + "\nfirst_name=Ali\nid=42\nusername=ali";
        try {
            byte[] key = MessageDigest.getInstance("SHA-256").digest(BOT_TOKEN.getBytes(StandardCharsets.UTF_8));
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            dto.setHash(HexFormat.of().formatHex(mac.doFinal(check.getBytes(StandardCharsets.UTF_8))));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return dto;
    }
}
