package org.platform.life_log.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.mapper.AuthMapper;
import org.platform.life_log.mapper.UserMapper;
import org.platform.life_log.payload.api.AuthDTO;
import org.platform.life_log.payload.api.UserDTO;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.auth.GoogleIdTokenVerifier;
import org.platform.life_log.service.auth.RateLimiter;
import org.platform.life_log.service.auth.TelegramCodeLogin;
import org.platform.life_log.service.auth.TelegramLoginVerifier;
import org.platform.life_log.service.auth.TelegramWebAppVerifier;
import org.platform.life_log.service.contract.AuthService;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.contract.EmailVerificationService;
import org.platform.life_log.service.contract.JwtService;
import org.platform.life_log.service.contract.PasswordResetService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.service.contract.PushTokenService;
import org.platform.life_log.service.contract.RefreshTokenService;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.utils.Emails;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;
import org.telegram.telegrambots.meta.api.objects.User;

import java.time.Clock;
import java.util.UUID;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    // email topilmaganda ham parol solishtiriladi: javob vaqti bo'yicha email mavjudligi bilinmasin
    private static final String DUMMY_HASH = new BCryptPasswordEncoder(12).encode("lifelog-dummy");

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokens;
    private final TelegramLoginVerifier telegramVerifier;
    private final TelegramWebAppVerifier webAppVerifier;
    private final GoogleIdTokenVerifier googleVerifier;
    private final UserService userService;
    private final PlanService planService;
    private final DailyLimitService dailyLimit;
    private final EmailVerificationService verification;
    private final RateLimiter rateLimiter;
    private final AuthMapper authMapper;
    private final UserMapper userMapper;
    private final AppProp appProp;
    private final Clock clock;
    private final TransactionOperations tx;
    private final PasswordResetService passwordReset;
    private final TelegramCodeLogin telegramCodeLogin;
    private final PushTokenService pushTokens;

    // tranzaksiyasiz: SMTP kutilayotganda DB ulanishi band bo'lmasin
    @Override
    public AuthDTO.VerificationDTO register(AuthDTO.RegisterDTO dto, String ip) {
        AppProp.Web.RateLimit limits = appProp.getWeb().getRateLimit();
        rateLimiter.hit("register:ip:" + ip, limits.getRegisterPerIp(), limits.getRegisterWindow());
        verification.requireConfigured();
        String email = Emails.normalize(dto.getEmail());
        limitVerificationEmail(email);
        AppUser user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            user = authMapper.toEntity(dto, passwordEncoder);
            user.setPlan(planService.free());
            user.setAccessRequestedAt(clock.instant());
            try {
                user = userRepository.saveAndFlush(user);
            } catch (DataIntegrityViolationException e) {
                throw emailTaken();
            }
        } else if (user.isEmailVerified() || hasExternalLogin(user)) {
            throw emailTaken();
        } else if (user.getPasswordHash() == null || !passwordEncoder.matches(dto.getPassword(), user.getPasswordHash())) {
            // ikki xil paroldan qaysi biri email egasiniki ekani noma'lum: ikkalasi ham saqlanmaydi, egasi parolni tiklaydi
            if (userRepository.clearUnverifiedPassword(user.getId()) == 0) {
                throw emailTaken();
            }
            log.info("Registered again with another password, password cleared. userId={}", user.getId());
        }
        verification.send(user, email, null);
        return codeSent();
    }

    @Override
    public AuthDTO.TokenDTO verifyEmail(AuthDTO.VerifyEmailDTO dto, String ip) {
        limitVerifyAttempts(ip);
        AppUser user = userRepository.findByEmail(Emails.normalize(dto.getEmail()))
                .orElseThrow(() -> new ErrorMessageException("VERIFICATION_CODE_INVALID", HttpStatus.BAD_REQUEST));
        return tokens(requireNotBlocked(verification.confirmCode(user.getId(), dto.getCode())));
    }

    @Override
    public AuthDTO.TokenDTO verifyEmailLink(AuthDTO.VerifyLinkDTO dto, String ip) {
        limitVerifyAttempts(ip);
        return tokens(requireNotBlocked(verification.confirmLink(dto.getToken())));
    }

    @Override
    public void resendCode(AuthDTO.ResendCodeDTO dto, String ip) {
        limitSendPerIp(ip);
        verification.requireConfigured();
        String email = Emails.normalize(dto.getEmail());
        limitVerificationEmail(email);
        // email topilmasa yoki allaqachon tasdiqlangan bo'lsa ham javob bir xil (enumeration)
        userRepository.findByEmail(email)
                .filter(u -> !u.isEmailVerified())
                .ifPresent(verification::resend);
    }

    @Override
    public AuthDTO.TokenDTO login(AuthDTO.LoginDTO dto, String ip) {
        String email = Emails.normalize(dto.getEmail());
        AppProp.Web.RateLimit limits = appProp.getWeb().getRateLimit();
        rateLimiter.hit("login:ip:" + ip, limits.getLoginPerIp(), limits.getLoginWindow());
        rateLimiter.hit("login:" + email + ":" + ip, limits.getLoginPerEmailIp(), limits.getLoginWindow());
        AppUser user = userRepository.findByEmail(email).orElse(null);
        String hash = user == null || user.getPasswordHash() == null ? DUMMY_HASH : user.getPasswordHash();
        boolean matches = passwordEncoder.matches(dto.getPassword(), hash);
        if (user != null && user.getPasswordHash() == null) {
            // javobda sabab ko'rsatilmaydi (enumeration), faqat logda
            log.info("Password login rejected: account has no password. userId={}", user.getId());
        }
        if (user == null || user.getPasswordHash() == null || !matches) {
            throw new ErrorMessageException("INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED);
        }
        requireNotBlocked(user);
        if (!user.isEmailVerified()) {
            throw new ErrorMessageException("EMAIL_NOT_VERIFIED", HttpStatus.FORBIDDEN);
        }
        return tokens(user);
    }

    @Override
    public AuthDTO.CodeSentDTO forgotPassword(AuthDTO.ForgotPasswordDTO dto, String ip) {
        limitSendPerIp(ip);
        passwordReset.requireConfigured();
        String email = Emails.normalize(dto.getEmail());
        limitVerificationEmail(email);
        passwordReset.request(email);
        return new AuthDTO.CodeSentDTO(appProp.getVerification().getCodeTtl().toSeconds());
    }

    @Override
    public AuthDTO.TokenDTO resetPassword(AuthDTO.ResetPasswordDTO dto, String ip) {
        limitVerifyAttempts(ip);
        return tokens(passwordReset.reset(Emails.normalize(dto.getEmail()), dto.getCode(), dto.getNewPassword()));
    }

    @Override
    public AuthDTO.TokenDTO loginTelegram(AuthDTO.TelegramLoginDTO dto, String ip) {
        rateLimiter.hit("telegram:ip:" + ip, appProp.getWeb().getRateLimit().getLoginPerIp(),
                appProp.getWeb().getRateLimit().getLoginWindow());
        long telegramId = telegramVerifier.verify(dto);
        AppUser user = userService.upsertFromTelegram(toTelegramUser(telegramId, dto)).user();
        return tokens(requireNotBlocked(user));
    }

    @Override
    public AuthDTO.TokenDTO loginTelegramWebApp(AuthDTO.TelegramWebAppDTO dto, String ip) {
        rateLimiter.hit("telegram:ip:" + ip, appProp.getWeb().getRateLimit().getLoginPerIp(),
                appProp.getWeb().getRateLimit().getLoginWindow());
        TelegramWebAppVerifier.WebAppUser w = webAppVerifier.verify(dto.getInitData());
        User tg = User.builder().id(w.id()).isBot(false).firstName(w.firstName()).lastName(w.lastName())
                .userName(w.username()).languageCode(w.languageCode()).build();
        return tokens(requireNotBlocked(userService.upsertFromTelegram(tg).user()));
    }

    @Override
    public AuthDTO.TelegramCodeDTO startTelegramCode(String ip) {
        AppProp.Web.RateLimit limits = appProp.getWeb().getRateLimit();
        rateLimiter.hit("tg-code:ip:" + ip, limits.getLoginPerIp(), limits.getLoginWindow());
        return telegramCodeLogin.open();
    }

    @Override
    public AuthDTO.TokenDTO verifyTelegramCode(AuthDTO.TelegramCodeVerifyDTO dto, String ip) {
        AppProp.Web.RateLimit limits = appProp.getWeb().getRateLimit();
        rateLimiter.hit("tg-code-verify:ip:" + ip, limits.getLoginPerIp(), limits.getLoginWindow());
        long userId = telegramCodeLogin.consume(dto.getRequestId(), dto.getCode());
        return tokens(requireNotBlocked(userRepository.findByIdOrElseThrow(userId)));
    }

    @Override
    public AuthDTO.TokenDTO loginTelegramCode(AuthDTO.CodeDTO dto, String ip) {
        AppProp.Web.RateLimit limits = appProp.getWeb().getRateLimit();
        rateLimiter.hit("tg-code-verify:ip:" + ip, limits.getLoginPerIp(), limits.getLoginWindow());
        long userId = telegramCodeLogin.consumeDirectCode(dto.getCode());
        return tokens(requireNotBlocked(userRepository.findByIdOrElseThrow(userId)));
    }

    // Google tekshiruvi tranzaksiyadan oldin: tarmoq kutilayotganda DB ulanishi band bo'lmasin
    @Override
    public AuthDTO.TokenDTO loginGoogle(AuthDTO.GoogleLoginDTO dto, String ip) {
        AppProp.Web.RateLimit limits = appProp.getWeb().getRateLimit();
        rateLimiter.hit("google:ip:" + ip, limits.getLoginPerIp(), limits.getLoginWindow());
        GoogleIdTokenVerifier.GoogleIdentity g = googleVerifier.verify(dto.getIdToken());
        return tx.execute(status -> loginGoogle(g));
    }

    private AuthDTO.TokenDTO loginGoogle(GoogleIdTokenVerifier.GoogleIdentity g) {
        AppUser user = userRepository.findByGoogleId(g.sub()).orElse(null);
        if (user != null) {
            // eski ulangan akkauntlar: email bo'sh qolgan bo'lsa shu kirishda to'ldiriladi
            fillEmailFromGoogle(user, g);
        } else {
            // email_verified tekshirilgan, shuning uchun email bo'yicha ulash xavfsiz
            user = userRepository.findByEmail(g.email()).orElse(null);
            if (user != null && !user.isEmailVerified()) {
                user = claimUnverified(user);
            }
            if (user != null) {
                attachGoogle(user, g);
            } else {
                user = createGoogleUser(g);
            }
        }
        return tokens(requireNotBlocked(user));
    }

    @Override
    public AuthDTO.TokenDTO refresh(AuthDTO.RefreshDTO dto) {
        RefreshTokenService.Rotated rotated = refreshTokens.rotate(dto.getRefreshToken());
        AppUser user = requireNotBlocked(rotated.user());
        return authMapper.toDTO(
                jwtService.accessToken(user, rotated.sessionId()), rotated.refreshToken(), appProp.getWeb().getAccessTtl().toSeconds());
    }

    @Override
    public void logout(AuthDTO.RefreshDTO dto) {
        refreshTokens.revoke(dto.getRefreshToken());
    }

    @Override
    public void logoutAll(AppUser u) {
        refreshTokens.revokeAll(u.getId());
    }

    @Override
    @Transactional
    public void linkTelegram(AppUser u, AuthDTO.TelegramLoginDTO dto) {
        long telegramId = telegramVerifier.verify(dto);
        AppUser user = userRepository.findByIdOrElseThrow(u.getId());
        if (user.getTelegramId() != null) {
            throw new ErrorMessageException("TELEGRAM_ALREADY_LINKED", HttpStatus.CONFLICT);
        }
        if (userRepository.findByTelegramId(telegramId).isPresent()) {
            throw new ErrorMessageException("TELEGRAM_ALREADY_REGISTERED", HttpStatus.CONFLICT);
        }
        user.setTelegramId(telegramId);
        user.setUsername(dto.getUsername());
        if (user.getFirstName() == null) {
            user.setFirstName(dto.getFirstName());
        }
        if (user.getLastName() == null) {
            user.setLastName(dto.getLastName());
        }
        userRepository.save(user);
    }

    // Google tekshiruvi tranzaksiyadan oldin: tarmoq kutilayotganda DB ulanishi band bo'lmasin
    @Override
    public void linkGoogle(AppUser u, AuthDTO.GoogleLoginDTO dto) {
        GoogleIdTokenVerifier.GoogleIdentity g = googleVerifier.verify(dto.getIdToken());
        tx.executeWithoutResult(status -> linkGoogle(u.getId(), g));
    }

    private void linkGoogle(long userId, GoogleIdTokenVerifier.GoogleIdentity g) {
        AppUser user = userRepository.findByIdOrElseThrow(userId);
        if (user.getGoogleId() != null) {
            throw new ErrorMessageException("GOOGLE_ALREADY_LINKED", HttpStatus.CONFLICT);
        }
        if (userRepository.findByGoogleId(g.sub()).isPresent()) {
            throw new ErrorMessageException("GOOGLE_ALREADY_REGISTERED", HttpStatus.CONFLICT);
        }
        attachGoogle(user, g);
    }

    // tranzaksiyasiz: SMTP kutilayotganda DB ulanishi band bo'lmasin
    @Override
    public AuthDTO.VerificationDTO setCredentials(AppUser u, AuthDTO.CredentialsDTO dto) {
        AppUser user = userRepository.findByIdOrElseThrow(u.getId());
        String email = Emails.normalize(dto.getEmail());
        // Google'dan email olgan, lekin paroli yo'q akkaunt shu email bilan parol qo'ya oladi
        if (user.getPasswordHash() != null || (user.getEmail() != null && !user.getEmail().equals(email))) {
            throw new ErrorMessageException("CREDENTIALS_ALREADY_SET", HttpStatus.CONFLICT);
        }
        if (user.isEmailVerified()) {
            user.setPasswordHash(passwordEncoder.encode(dto.getPassword()));
            userRepository.save(user);
            return new AuthDTO.VerificationDTO(false, 0);
        }
        if (user.getEmail() == null && userRepository.findByEmail(email).isPresent()) {
            throw emailTaken();
        }
        verification.requireConfigured();
        limitVerificationEmail(email);
        verification.send(user, email, passwordEncoder.encode(dto.getPassword()));
        return codeSent();
    }

    @Override
    public void confirmCredentials(AppUser u, AuthDTO.CodeDTO dto) {
        verification.confirmCode(u.getId(), dto.getCode());
    }

    @Override
    @Transactional
    public void changePassword(AppUser u, AuthDTO.PasswordDTO dto) {
        AppUser user = userRepository.findByIdOrElseThrow(u.getId());
        if (user.getPasswordHash() == null || !passwordEncoder.matches(dto.getCurrentPassword(), user.getPasswordHash())) {
            throw new ErrorMessageException("INVALID_CREDENTIALS", HttpStatus.UNAUTHORIZED);
        }
        user.setPasswordHash(passwordEncoder.encode(dto.getNewPassword()));
        userRepository.save(user);
        refreshTokens.revokeAll(user.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public UserDTO.MeDTO me(AppUser u, UUID sessionId) {
        return userMapper.toDTO(u, planService.effective(u).getCode(), planService.dailyTokenLimit(u), dailyLimit.usedToday(u),
                pushTokens.isRequired(sessionId));
    }

    private AuthDTO.TokenDTO tokens(AppUser user) {
        UUID sessionId = UUID.randomUUID();
        return authMapper.toDTO(
                jwtService.accessToken(user, sessionId), refreshTokens.issue(user, sessionId), appProp.getWeb().getAccessTtl().toSeconds());
    }

    /**
     * Email tasdiqlanmagan akkaunt: parolni egasi qo'ygani noma'lum (oldindan egallash hujumi), shuning uchun o'chiriladi.
     * Telegram yoki boshqa Google ulangan bo'lsa akkaunt begonaniki bo'lishi mumkin: undan email olinadi va null qaytadi.
     */
    private AppUser claimUnverified(AppUser user) {
        log.info("Unverified email claimed by Google owner. userId={}, detached={}", user.getId(), hasExternalLogin(user));
        refreshTokens.revokeAll(user.getId());
        user.setPasswordHash(null);
        if (hasExternalLogin(user)) {
            user.setEmail(null);
            userRepository.saveAndFlush(user);
            return null;
        }
        user.setEmailVerified(true);
        return user;
    }

    private static boolean hasExternalLogin(AppUser user) {
        return user.getTelegramId() != null || user.getGoogleId() != null;
    }

    private void limitVerificationEmail(String email) {
        AppProp.Web.RateLimit limits = appProp.getWeb().getRateLimit();
        rateLimiter.hit("verify-send:" + email, limits.getVerifySendPerEmail(), limits.getVerifySendWindow());
    }

    private void limitSendPerIp(String ip) {
        AppProp.Web.RateLimit limits = appProp.getWeb().getRateLimit();
        rateLimiter.hit("verify-send:ip:" + ip, limits.getVerifySendPerIp(), limits.getVerifySendWindow());
    }

    private void limitVerifyAttempts(String ip) {
        AppProp.Web.RateLimit limits = appProp.getWeb().getRateLimit();
        rateLimiter.hit("verify:ip:" + ip, limits.getLoginPerIp(), limits.getLoginWindow());
    }

    private AuthDTO.VerificationDTO codeSent() {
        return new AuthDTO.VerificationDTO(true, appProp.getVerification().getCodeTtl().toSeconds());
    }

    private void attachGoogle(AppUser user, GoogleIdTokenVerifier.GoogleIdentity g) {
        user.setGoogleId(g.sub());
        if (user.getAvatarUrl() == null) {
            user.setAvatarUrl(g.picture());
        }
        if (user.getFirstName() == null) {
            user.setFirstName(g.givenName());
        }
        fillEmailFromGoogle(user, g);
        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new ErrorMessageException("GOOGLE_ALREADY_REGISTERED", HttpStatus.CONFLICT);
        }
    }

    /** Email bo'sh bo'lsa Google'ning tasdiqlangan emailini yozadi; boshqa userda band bo'lsa jim o'tkazib yuboradi. */
    private void fillEmailFromGoogle(AppUser user, GoogleIdTokenVerifier.GoogleIdentity g) {
        if (user.getEmail() != null) {
            return;
        }
        if (userRepository.existsByEmailAndIdNot(g.email(), user.getId())) {
            log.info("Google email already taken, skipped. userId={}", user.getId());
            return;
        }
        user.setEmail(g.email());
        user.setEmailVerified(true);
    }

    private AppUser createGoogleUser(GoogleIdTokenVerifier.GoogleIdentity g) {
        AppUser user = new AppUser();
        user.setEmail(g.email());
        user.setEmailVerified(true);
        user.setGoogleId(g.sub());
        user.setFirstName(g.givenName());
        user.setAvatarUrl(g.picture());
        user.setRole(Role.USER);
        user.setPlan(planService.free());
        user.setAccessRequestedAt(clock.instant());
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // parallel so'rov xuddi shu akkauntni yaratib ulgurdi
            throw new ErrorMessageException("GOOGLE_ALREADY_REGISTERED", HttpStatus.CONFLICT);
        }
    }

    private AppUser requireNotBlocked(AppUser user) {
        if (user.getRole() == Role.BLOCKED) {
            throw new ErrorMessageException("ACCOUNT_BLOCKED", HttpStatus.FORBIDDEN);
        }
        return user;
    }

    private static User toTelegramUser(long telegramId, AuthDTO.TelegramLoginDTO dto) {
        return User.builder()
                .id(telegramId)
                .isBot(false)
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .userName(dto.getUsername())
                .build();
    }

    private static ErrorMessageException emailTaken() {
        return new ErrorMessageException("EMAIL_TAKEN", HttpStatus.CONFLICT);
    }
}
