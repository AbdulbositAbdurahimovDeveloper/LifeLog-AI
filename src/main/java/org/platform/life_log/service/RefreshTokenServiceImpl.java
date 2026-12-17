package org.platform.life_log.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.RefreshToken;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.repository.RefreshTokenRepository;
import org.platform.life_log.service.contract.RefreshTokenService;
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

    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenRepository repository;
    private final AppProp appProp;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Override
    @Transactional
    public String issue(AppUser u) {
        return create(u, UUID.randomUUID());
    }

    // noRollbackFor: qayta ishlatish aniqlanganda family bekor qilinishi saqlanib qolsin
    @Override
    @Transactional(noRollbackFor = ErrorMessageException.class)
    public Rotated rotate(String refreshToken) {
        Instant now = Instant.now(clock);
        RefreshToken token = repository.findByTokenHash(hash(refreshToken)).orElseThrow(this::unauthorized);
        if (repository.markUsed(token.getId(), now) == 0) {
            log.warn("Refresh token reuse detected. userId={}", token.getUser().getId());
            repository.revokeFamily(token.getFamilyId(), now);
            throw unauthorized();
        }
        if (token.getExpiresAt().isBefore(now)) {
            throw unauthorized();
        }
        return new Rotated(token.getUser(), create(token.getUser(), token.getFamilyId()));
    }

    @Override
    @Transactional
    public void revoke(String refreshToken) {
        repository.findByTokenHash(hash(refreshToken))
                .ifPresent(t -> repository.revokeFamily(t.getFamilyId(), Instant.now(clock)));
    }

    @Override
    @Transactional
    public void revokeAll(long userId) {
        repository.revokeAllOfUser(userId, Instant.now(clock));
    }

    private String create(AppUser u, UUID familyId) {
        byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        RefreshToken token = new RefreshToken();
        token.setUser(u);
        token.setFamilyId(familyId);
        token.setTokenHash(hash(raw));
        token.setExpiresAt(Instant.now(clock).plus(appProp.getWeb().getRefreshTtl()));
        repository.save(token);
        return raw;
    }

    private static String hash(String raw) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private ErrorMessageException unauthorized() {
        return new ErrorMessageException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED);
    }
}
