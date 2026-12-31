package org.platform.life_log.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.RefreshToken;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.repository.PushTokenRepository;
import org.platform.life_log.repository.RefreshTokenRepository;
import org.platform.life_log.service.contract.RefreshTokenService;
import org.platform.life_log.utils.SecureTokens;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    // Ikki tab yoki yetib kelmagan javob: eski token shu muddatda qayta kelsa o'g'irlik emas
    private static final Duration REUSE_GRACE = Duration.ofSeconds(30);

    private final RefreshTokenRepository repository;
    private final PushTokenRepository pushTokens;
    private final AppProp appProp;
    private final Clock clock;

    @Override
    @Transactional
    public String issue(AppUser u, UUID sessionId) {
        return create(u, sessionId);
    }

    // noRollbackFor: qayta ishlatish aniqlanganda family bekor qilinishi saqlanib qolsin
    @Override
    @Transactional(noRollbackFor = ErrorMessageException.class)
    public Rotated rotate(String refreshToken) {
        Instant now = Instant.now(clock);
        RefreshToken token = repository.findByTokenHash(SecureTokens.hash(refreshToken)).orElseThrow(this::unauthorized);
        if (repository.markUsed(token.getId(), now) == 0
                && !repository.existsByIdAndUsedAtAfterAndRevokedAtIsNull(token.getId(), now.minus(REUSE_GRACE))) {
            log.warn("Refresh token reuse detected. userId={}", token.getUser().getId());
            revokeSession(token.getFamilyId(), now);
            throw unauthorized();
        }
        if (token.getExpiresAt().isBefore(now)) {
            throw unauthorized();
        }
        return new Rotated(token.getUser(), create(token.getUser(), token.getFamilyId()), token.getFamilyId());
    }

    @Override
    @Transactional
    public void revoke(String refreshToken) {
        repository.findByTokenHash(SecureTokens.hash(refreshToken))
                .ifPresent(t -> revokeSession(t.getFamilyId(), Instant.now(clock)));
    }

    @Override
    @Transactional
    public void revokeAll(long userId) {
        repository.revokeAllOfUser(userId, Instant.now(clock));
        pushTokens.deleteByUserId(userId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActive(UUID sessionId) {
        return repository.existsByFamilyIdAndRevokedAtIsNullAndExpiresAtAfter(sessionId, Instant.now(clock));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasActiveSession(long userId) {
        return repository.existsByUserIdAndRevokedAtIsNullAndExpiresAtAfter(userId, Instant.now(clock));
    }

    // chiqqan odamning xabari shu qurilmada ko'rinib qolmasin
    private void revokeSession(UUID sessionId, Instant now) {
        repository.revokeFamily(sessionId, now);
        pushTokens.deleteBySessionId(sessionId);
    }

    private String create(AppUser u, UUID familyId) {
        String raw = SecureTokens.random();
        RefreshToken token = new RefreshToken();
        token.setUser(u);
        token.setFamilyId(familyId);
        token.setTokenHash(SecureTokens.hash(raw));
        token.setExpiresAt(Instant.now(clock).plus(appProp.getWeb().getRefreshTtl()));
        repository.save(token);
        return raw;
    }

    private ErrorMessageException unauthorized() {
        return new ErrorMessageException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED);
    }
}
