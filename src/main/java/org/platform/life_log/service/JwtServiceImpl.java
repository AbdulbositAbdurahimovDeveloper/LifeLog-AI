package org.platform.life_log.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.service.contract.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 21:30
 */
@Service
@RequiredArgsConstructor
public class JwtServiceImpl implements JwtService {

    private static final int MIN_SECRET_BYTES = 32;
    private static final String TYPE = "type";
    private static final String ACCESS = "access";
    private static final String SESSION = "sid";

    private final AppProp appProp;
    private final Clock clock;

    private SecretKey key;

    @PostConstruct
    void init() {
        byte[] secret = appProp.getWeb().getJwtSecret().getBytes(StandardCharsets.UTF_8);
        if (secret.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("lifelog.web.jwt-secret (WEB_JWT_SECRET) must be at least 32 bytes");
        }
        key = Keys.hmacShaKeyFor(secret);
    }

    @Override
    public String accessToken(AppUser u, UUID sessionId) {
        Instant now = Instant.now(clock);
        return Jwts.builder()
                .subject(String.valueOf(u.getId()))
                .claim(TYPE, ACCESS)
                .claim(SESSION, sessionId == null ? null : sessionId.toString())
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(appProp.getWeb().getAccessTtl())))
                .signWith(key)
                .compact();
    }

    @Override
    public Access parse(String accessToken) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(Instant.now(clock)))
                    .build()
                    .parseSignedClaims(accessToken)
                    .getPayload();
            if (!ACCESS.equals(claims.get(TYPE, String.class))) {
                throw unauthorized();
            }
            String session = claims.get(SESSION, String.class);
            return new Access(Long.parseLong(claims.getSubject()), session == null ? null : UUID.fromString(session));
        } catch (JwtException | IllegalArgumentException e) {
            throw unauthorized();
        }
    }

    private ErrorMessageException unauthorized() {
        return new ErrorMessageException("UNAUTHORIZED", HttpStatus.UNAUTHORIZED);
    }
}
