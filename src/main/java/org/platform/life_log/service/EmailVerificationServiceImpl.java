package org.platform.life_log.service;

import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.EmailVerification;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.repository.EmailVerificationRepository;
import org.platform.life_log.service.auth.VerificationMailer;
import org.platform.life_log.service.contract.EmailVerificationService;
import org.platform.life_log.service.contract.RefreshTokenService;
import org.platform.life_log.utils.SecureTokens;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/23/26 12:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailVerificationServiceImpl implements EmailVerificationService {

    private final EmailVerificationRepository repository;
    private final AppUserRepository userRepository;
    private final RefreshTokenService refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final VerificationMailer mailer;
    private final AppProp appProp;
    private final Clock clock;

    @Override
    public void requireConfigured() {
        mailer.requireConfigured();
    }

    @Override
    public void send(AppUser user, String email, String passwordHash) {
        AppProp.Verification props = appProp.getVerification();
        String code = SecureTokens.code(props.getCodeLength(), props.getCodeChars());
        String token = SecureTokens.random();
        EmailVerification v = new EmailVerification();
        v.setUser(user);
        v.setEmail(email);
        v.setPasswordHash(passwordHash);
        v.setCodeHash(passwordEncoder.encode(code));
        v.setTokenHash(SecureTokens.hash(token));
        v.setExpiresAt(clock.instant().plus(props.getCodeTtl()));
        repository.save(v);
        repository.deleteOlder(user.getId(), v.getId());
        mailer.send(user.getId(), email, code, token);
    }

    @Override
    public void resend(AppUser user) {
        String passwordHash = repository.findFirstByUserIdOrderByIdDesc(user.getId())
                .map(EmailVerification::getPasswordHash)
                .orElse(null);
        send(user, user.getEmail(), passwordHash);
    }

    // noRollbackFor: noto'g'ri urinish soni saqlanib qolsin
    @Override
    @Transactional(noRollbackFor = ErrorMessageException.class)
    public AppUser confirmCode(long userId, String code) {
        EmailVerification v = repository.findFirstByUserIdOrderByIdDesc(userId).orElseThrow(this::invalid);
        if (repository.addAttempt(v.getId(), appProp.getVerification().getMaxAttempts()) == 0
                || !passwordEncoder.matches(code.trim(), v.getCodeHash())) {
            throw invalid();
        }
        return confirm(v);
    }

    @Override
    @Transactional(noRollbackFor = ErrorMessageException.class)
    public AppUser confirmLink(String token) {
        return confirm(repository.findByTokenHash(SecureTokens.hash(token)).orElseThrow(this::invalid));
    }

    private AppUser confirm(EmailVerification v) {
        AppUser user = userRepository.findByIdOrElseThrow(v.getUser().getId());
        // kod yuborilgandan keyin email Google orqali tasdiqlangan yoki admin uni almashtirgan bo'lishi mumkin
        boolean outdated = user.isEmailVerified() || (user.getEmail() != null && !user.getEmail().equals(v.getEmail()));
        if (outdated || v.getExpiresAt().isBefore(clock.instant()) || repository.consume(v.getId()) == 0) {
            throw invalid();
        }
        if (userRepository.existsByEmailAndIdNot(v.getEmail(), user.getId())) {
            throw new ErrorMessageException("EMAIL_TAKEN", HttpStatus.CONFLICT);
        }
        if (v.getPasswordHash() != null) {
            if (user.getPasswordHash() != null && !user.getPasswordHash().equals(v.getPasswordHash())) {
                // eski parolni email egasi qo'ymagan bo'lishi mumkin: u bilan ochilgan seanslar yopiladi
                refreshTokens.revokeAll(user.getId());
            }
            user.setPasswordHash(v.getPasswordHash());
        } else if (user.getPasswordHash() == null) {
            // register parolni o'chirgan bo'lishi mumkin: o'sha parol bilan ochilgan seanslar ham yopiladi
            refreshTokens.revokeAll(user.getId());
        }
        user.setEmail(v.getEmail());
        user.setEmailVerified(true);
        log.info("Email verified. userId={}", user.getId());
        return userRepository.saveAndFlush(user);
    }

    private ErrorMessageException invalid() {
        return new ErrorMessageException("VERIFICATION_CODE_INVALID", HttpStatus.BAD_REQUEST);
    }
}
