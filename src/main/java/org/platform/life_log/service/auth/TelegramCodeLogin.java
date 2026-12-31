package org.platform.life_log.service.auth;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.exception.RateLimitedException;
import org.platform.life_log.payload.api.AuthDTO;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.utils.SecureTokens;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * "Telegram bilan kirish" (mobil ilova): so'rov Redis'da yashaydi, kodni bot beradi.
 * Skriptlar atomik; HSET va HINCRBY kalitning TTL'iga tegmaydi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/26/26 20:00
 */
@Component
@RequiredArgsConstructor
public class TelegramCodeLogin {

    private static final String PREFIX = "lifelog:tg-login:";
    private static final int REQUEST_ID_BYTES = 24;
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final RedisScript<Long> CREATE = new DefaultRedisScript<>("""
            redis.call('HSET', KEYS[1], 'attempts', 0)
            return redis.call('PEXPIRE', KEYS[1], ARGV[1])
            """, Long.class);

    // so'rovni birinchi ochgan Telegram foydalanuvchisi egasi bo'lib qoladi
    private static final RedisScript<Long> CLAIM = new DefaultRedisScript<>("""
            if redis.call('EXISTS', KEYS[1]) == 0 then return 0 end
            local owner = redis.call('HGET', KEYS[1], 'telegramId')
            if owner and owner ~= ARGV[1] then return 0 end
            redis.call('HSET', KEYS[1], 'telegramId', ARGV[1], 'userId', ARGV[2], 'code', ARGV[3])
            return 1
            """, Long.class);

    // to'g'ri kod: so'rov o'chadi va userId qaytadi; aks holda 0
    private static final RedisScript<Long> CONSUME = new DefaultRedisScript<>("""
            local code = redis.call('HGET', KEYS[1], 'code')
            if not code then return 0 end
            if code ~= ARGV[1] then
              if redis.call('HINCRBY', KEYS[1], 'attempts', 1) >= tonumber(ARGV[2]) then redis.call('DEL', KEYS[1]) end
              return 0
            end
            local userId = redis.call('HGET', KEYS[1], 'userId')
            redis.call('DEL', KEYS[1])
            return tonumber(userId)
            """, Long.class);

    // /login kodi: CODE_PREFIX + kod xeshi -> userId, USER_PREFIX + userId -> faol kod xeshi
    private static final String CODE_PREFIX = "lifelog:tg-code:";
    private static final String USER_PREFIX = "lifelog:tg-code-user:";

    // band kod qayta berilmaydi; odamning oldingi kodi o'chadi (faqat hali o'ziniki bo'lsa)
    private static final RedisScript<Long> ISSUE_DIRECT = new DefaultRedisScript<>("""
            if redis.call('EXISTS', KEYS[1]) == 1 then return 0 end
            local old = redis.call('GET', KEYS[2])
            if old and redis.call('GET', ARGV[4] .. old) == ARGV[1] then redis.call('DEL', ARGV[4] .. old) end
            redis.call('SET', KEYS[1], ARGV[1], 'PX', ARGV[2])
            redis.call('SET', KEYS[2], ARGV[3], 'PX', ARGV[2])
            return 1
            """, Long.class);

    // xato kodlar hamma uchun birga sanaladi: kod so'rovga bog'lanmagan, bitta taxmin barcha faol kodlarga tushadi
    private static final String FAILURES_KEY = "lifelog:tg-code-failures";

    // to'g'ri kod: o'chadi va userId qaytadi; xato: 0; limit tugagan bo'lsa kod tekshirilmaydi, minus qolgan millisekund
    private static final RedisScript<Long> CONSUME_DIRECT = new DefaultRedisScript<>("""
            if tonumber(redis.call('GET', KEYS[2]) or '0') >= tonumber(ARGV[1]) then
              return -math.max(redis.call('PTTL', KEYS[2]), 1)
            end
            local userId = redis.call('GET', KEYS[1])
            if userId then
              redis.call('DEL', KEYS[1])
              return tonumber(userId)
            end
            if redis.call('INCR', KEYS[2]) == 1 then redis.call('PEXPIRE', KEYS[2], ARGV[2]) end
            return 0
            """, Long.class);

    private final StringRedisTemplate redis;
    private final TelegramApi api;
    private final AppProp appProp;

    // getMe bir marta chaqiriladi
    private volatile String botUsername;

    public AuthDTO.TelegramCodeDTO open() {
        String token = appProp.getTelegram().getBotToken();
        if (token == null || token.isBlank()) {
            throw new ErrorMessageException("TELEGRAM_NOT_CONFIGURED", HttpStatus.SERVICE_UNAVAILABLE);
        }
        if (botUsername == null) {
            botUsername = api.botUsername();
        }
        byte[] bytes = new byte[REQUEST_ID_BYTES];
        RANDOM.nextBytes(bytes);
        String requestId = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        long ttlMillis = appProp.getVerification().getCodeTtl().toMillis();
        redis.execute(CREATE, List.of(PREFIX + requestId), String.valueOf(ttlMillis));
        return new AuthDTO.TelegramCodeDTO(
                requestId, "https://t.me/" + botUsername + "?start=login_" + requestId, ttlMillis / 1000);
    }

    /** Yangi kod; so'rov yo'q, eskirgan yoki boshqa odamniki bo'lsa bo'sh. */
    public Optional<String> issueCode(String requestId, AppUser user) {
        AppProp.Verification props = appProp.getVerification();
        String code = SecureTokens.code(props.getCodeLength(), props.getCodeChars());
        Long claimed = redis.execute(CLAIM, List.of(PREFIX + requestId),
                String.valueOf(user.getTelegramId()), String.valueOf(user.getId()), hash(requestId, code));
        return claimed != null && claimed == 1 ? Optional.of(code) : Optional.empty();
    }

    /** Kod bir martalik: to'g'ri bo'lsa userId, aks holda VERIFICATION_CODE_INVALID. */
    public long consume(String requestId, String code) {
        Long userId = redis.execute(CONSUME, List.of(PREFIX + requestId),
                hash(requestId, code.trim()), String.valueOf(appProp.getVerification().getMaxAttempts()));
        if (userId == null || userId == 0) {
            throw new ErrorMessageException("VERIFICATION_CODE_INVALID", HttpStatus.BAD_REQUEST);
        }
        return userId;
    }

    /** "/login" kodi: so'rovsiz, ilovaga qo'lda yoziladi. Odamda bir vaqtda bitta faol kod. */
    public String issueDirectCode(AppUser user) {
        AppProp.Verification props = appProp.getVerification();
        String ttlMillis = String.valueOf(props.getCodeTtl().toMillis());
        String userId = String.valueOf(user.getId());
        while (true) {
            String code = SecureTokens.code(props.getCodeLength(), props.getCodeChars());
            String codeHash = SecureTokens.hash(code);
            Long issued = redis.execute(ISSUE_DIRECT, List.of(CODE_PREFIX + codeHash, USER_PREFIX + userId),
                    userId, ttlMillis, codeHash, CODE_PREFIX);
            if (issued != null && issued == 1) {
                return code;
            }
        }
    }

    /** "/login" kodi bir martalik: to'g'ri bo'lsa userId, aks holda VERIFICATION_CODE_INVALID yoki RateLimitedException. */
    public long consumeDirectCode(String code) {
        AppProp.Web.RateLimit limits = appProp.getWeb().getRateLimit();
        Long result = redis.execute(CONSUME_DIRECT,
                List.of(CODE_PREFIX + SecureTokens.hash(code.trim()), FAILURES_KEY),
                String.valueOf(limits.getLoginCodeFailures()), String.valueOf(limits.getLoginWindow().toMillis()));
        if (result != null && result < 0) {
            throw new RateLimitedException((-result + 999) / 1000);
        }
        if (result == null || result == 0) {
            throw new ErrorMessageException("VERIFICATION_CODE_INVALID", HttpStatus.BAD_REQUEST);
        }
        return result;
    }

    private static String hash(String requestId, String code) {
        return SecureTokens.hash(requestId + ":" + code);
    }
}
