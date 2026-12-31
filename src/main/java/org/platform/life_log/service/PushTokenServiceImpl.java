package org.platform.life_log.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.payload.api.PushTokenDTO;
import org.platform.life_log.repository.PushTokenRepository;
import org.platform.life_log.service.contract.PushTokenService;
import org.platform.life_log.service.contract.RefreshTokenService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:09
 */
@Service
@RequiredArgsConstructor
public class PushTokenServiceImpl implements PushTokenService {

    private static final Duration REFRESH_EVERY = Duration.ofHours(24);

    private final PushTokenRepository repository;
    private final RefreshTokenService refreshTokens;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public boolean isRequired(UUID sessionId) {
        // seans raqamisiz eski access token: ko'pi bilan 15 daqiqada yangisi keladi
        return sessionId != null
                && !repository.existsBySessionIdAndLastSeenAtAfter(sessionId, Instant.now(clock).minus(REFRESH_EVERY));
    }

    @Override
    @Transactional
    public void save(AppUser u, UUID sessionId, PushTokenDTO.SaveDTO dto) {
        // Chiqilgandan keyin ham access token 15 daqiqa yaroqli: yopilgan seansga token yozilmasin.
        // 401 da front seansni yangilab, so'rovni o'zi takrorlaydi
        if (sessionId == null || !refreshTokens.isActive(sessionId)) {
            throw new ErrorMessageException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED);
        }
        repository.upsert(u.getId(), sessionId, dto.getToken(), dto.getPlatform().name(), Instant.now(clock));
        // Firebase tokenni almashtirgan: shu qurilmaning eskisi kerak emas
        repository.deleteOthersOfSession(sessionId, dto.getToken());
    }

    @Override
    @Transactional
    public void delete(UUID sessionId) {
        repository.deleteBySessionId(sessionId);
    }
}
