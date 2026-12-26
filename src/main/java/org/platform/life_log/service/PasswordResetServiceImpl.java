package org.platform.life_log.service;

import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.PasswordReset;
import org.platform.life_log.enums.Role;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.repository.PasswordResetRepository;
import org.platform.life_log.service.auth.VerificationMailer;
import org.platform.life_log.service.contract.PasswordResetService;
import org.platform.life_log.service.contract.RefreshTokenService;
import org.platform.life_log.utils.SecureTokens;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/25/26 12:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetServiceImpl implements PasswordResetService {

    // kod bo'lmaganda ham solishtiriladi: javob vaqti bo'yicha akkaunt borligi bilinmasin
    private static final String DUMMY_HASH = new BCryptPasswordEncoder(12).encode("lifelog-dummy");

    private final PasswordResetRepository repository;
    private final AppUserRepository userRepository;
    private final RefreshTokenService refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final VerificationMailer mailer;
    private final AppProp appProp;
    private final Clock clock;
    private final TaskExecutor applicationTaskExecutor;

    @Override
    public void requireConfigured() {
        mailer.requireConfigured();
    }

    @Override
    public void request(String email) {
        applicationTaskExecutor.execute(() -> {
            try {
                userRepository.findByEmail(email).ifPresent(this::send);
            } catch (RuntimeException e) {
                // SMTP xatosini mailer o'zi loglaydi; xabarda email bo'lishi mumkin
                log.error("Password reset request failed. error={}", e.getClass().getSimpleName());
            }
        });
    }

    // noRollbackFor: noto'g'ri urinish soni saqlanib qolsin
    @Override
    @Transactional(noRollbackFor = ErrorMessageException.class)
    public AppUser reset(String email, String code, String newPassword) {
        AppUser user = userRepository.findByEmail(email).orElse(null);
        PasswordReset r = user == null ? null : repository.findFirstByUserIdOrderByIdDesc(user.getId()).orElse(null);
        boolean matches = passwordEncoder.matches(code.trim(), r == null ? DUMMY_HASH : r.getCodeHash());
        if (r == null
                || repository.addAttempt(r.getId(), appProp.getVerification().getMaxAttempts()) == 0
                || !matches
                || !r.getEmail().equals(user.getEmail())
                || r.getExpiresAt().isBefore(clock.instant())
                || repository.consume(r.getId()) == 0) {
            throw new ErrorMessageException("RESET_CODE_INVALID", HttpStatus.BAD_REQUEST);
        }
        // kod egasi tasdiqlangandan keyin aytiladi (login'dagi kabi), parol o'zgarmaydi
        if (user.getRole() == Role.BLOCKED) {
            throw new ErrorMessageException("ACCOUNT_BLOCKED", HttpStatus.FORBIDDEN);
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setEmailVerified(true);
        userRepository.saveAndFlush(user);
        refreshTokens.revokeAll(user.getId());
        log.info("Password reset. userId={}", user.getId());
        return user;
    }

    private void send(AppUser user) {
        AppProp.Verification props = appProp.getVerification();
        String code = SecureTokens.code(props.getCodeLength(), props.getCodeChars());
        PasswordReset r = new PasswordReset();
        r.setUser(user);
        r.setEmail(user.getEmail());
        r.setCodeHash(passwordEncoder.encode(code));
        r.setExpiresAt(clock.instant().plus(props.getCodeTtl()));
        repository.save(r);
        repository.deleteOlder(user.getId(), r.getId());
        mailer.sendPasswordReset(user.getId(), user.getEmail(), code);
    }
}
