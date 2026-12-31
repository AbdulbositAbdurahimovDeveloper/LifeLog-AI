package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.AuthDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @Operation(summary = "Register", description = "Creates a USER account with email and password (FREE plan) and emails a verification code. Tokens are issued only after verification.")
    public ResponseEntity<ResponseDTO<?>> register(@Valid @RequestBody AuthDTO.RegisterDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.register(dto, request.getRemoteAddr())));
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Verify email by code", description = "Confirms the email with the code from the message and returns an access and refresh token. The code is valid for 5 minutes and 5 attempts.")
    public ResponseEntity<ResponseDTO<?>> verifyEmail(@Valid @RequestBody AuthDTO.VerifyEmailDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.verifyEmail(dto, request.getRemoteAddr())));
    }

    @PostMapping("/verify-email/link")
    @Operation(summary = "Verify email by link", description = "Not in use now: the message no longer contains the link. Confirms the email with a link token and returns an access and refresh token.")
    public ResponseEntity<ResponseDTO<?>> verifyEmailLink(@Valid @RequestBody AuthDTO.VerifyLinkDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.verifyEmailLink(dto, request.getRemoteAddr())));
    }

    @PostMapping("/verify-email/resend")
    @Operation(summary = "Resend the code", description = "Sends a new code and link; the previous ones stop working. The response is the same when the email is unknown or already verified.")
    public ResponseEntity<ResponseDTO<?>> resendCode(@Valid @RequestBody AuthDTO.ResendCodeDTO dto, HttpServletRequest request) {
        authService.resendCode(dto, request.getRemoteAddr());
        return ResponseEntity.ok(ResponseDTO.success(null));
    }

    @PostMapping("/login")
    @Operation(summary = "Login", description = "Checks email and password and returns an access and refresh token. 403 EMAIL_NOT_VERIFIED until the email is confirmed.")
    public ResponseEntity<ResponseDTO<?>> login(@Valid @RequestBody AuthDTO.LoginDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.login(dto, request.getRemoteAddr())));
    }

    @PostMapping("/password/forgot")
    @Operation(summary = "Forgot password", description = "Emails a 6-digit password reset code. The response is the same whether the account exists or not.")
    public ResponseEntity<ResponseDTO<?>> forgotPassword(@Valid @RequestBody AuthDTO.ForgotPasswordDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.forgotPassword(dto, request.getRemoteAddr())));
    }

    @PostMapping("/password/reset")
    @Operation(summary = "Reset password", description = "Sets a new password with the emailed code, marks the email verified, ends all sessions and returns a new access and refresh token.")
    public ResponseEntity<ResponseDTO<?>> resetPassword(@Valid @RequestBody AuthDTO.ResetPasswordDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.resetPassword(dto, request.getRemoteAddr())));
    }

    @PostMapping("/telegram")
    @Operation(summary = "Login with Telegram", description = "Verifies the Telegram Login Widget data (HMAC with the bot token, auth_date within 10 minutes, single use) and signs in. The first sign-in creates a USER account with the FREE plan.")
    public ResponseEntity<ResponseDTO<?>> telegram(@Valid @RequestBody AuthDTO.TelegramLoginDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.loginTelegram(dto, request.getRemoteAddr())));
    }

    @PostMapping("/telegram-webapp")
    @Operation(summary = "Login with Telegram Mini App", description = "Verifies Telegram Mini App initData (HMAC with key 'WebAppData', auth_date within 24 hours) and signs in. The first sign-in creates a USER account with the FREE plan.")
    public ResponseEntity<ResponseDTO<?>> telegramWebApp(@Valid @RequestBody AuthDTO.TelegramWebAppDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.loginTelegramWebApp(dto, request.getRemoteAddr())));
    }

    @PostMapping("/telegram-code")
    @Operation(summary = "Start Telegram code login", description = "Opens a login request for the mobile app and returns a bot link. The bot sends a 6-digit code to the person who opens the link. The request lives 5 minutes.")
    public ResponseEntity<ResponseDTO<?>> telegramCode(HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.startTelegramCode(request.getRemoteAddr())));
    }

    @PostMapping("/telegram-code/verify")
    @Operation(summary = "Verify Telegram code", description = "Exchanges the code from the bot for an access and refresh token. The code works once and allows 5 attempts.")
    public ResponseEntity<ResponseDTO<?>> verifyTelegramCode(@Valid @RequestBody AuthDTO.TelegramCodeVerifyDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.verifyTelegramCode(dto, request.getRemoteAddr())));
    }

    @PostMapping("/telegram-code/login")
    @Operation(summary = "Login with a /login code", description = "Exchanges the code the bot sends for /login for an access and refresh token. No requestId is needed, so the bot can be on another device. The code works once; a new /login replaces it. After 50 wrong codes from all clients within 15 minutes, every code is refused with 429 until the window ends.")
    public ResponseEntity<ResponseDTO<?>> loginTelegramCode(@Valid @RequestBody AuthDTO.CodeDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.loginTelegramCode(dto, request.getRemoteAddr())));
    }

    @PostMapping("/google")
    @Operation(summary = "Login with Google", description = "Verifies a Google ID token (signature, aud, iss, exp, email_verified) and signs in. A user with the same email gets the Google account linked (an unverified account that already has Telegram linked is never merged); otherwise a USER account with the FREE plan is created.")
    public ResponseEntity<ResponseDTO<?>> google(@Valid @RequestBody AuthDTO.GoogleLoginDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.loginGoogle(dto, request.getRemoteAddr())));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh token", description = "Exchanges a refresh token for a new access and refresh token pair. The old refresh token stops working; reusing it revokes the whole session.")
    public ResponseEntity<ResponseDTO<?>> refresh(@Valid @RequestBody AuthDTO.RefreshDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(authService.refresh(dto)));
    }

    @PostMapping("/logout")
    @Operation(summary = "Logout", description = "Revokes the session of the given refresh token. Always succeeds.")
    public ResponseEntity<ResponseDTO<?>> logout(@Valid @RequestBody AuthDTO.RefreshDTO dto) {
        authService.logout(dto);
        return ResponseEntity.ok(ResponseDTO.success(null));
    }

    @PostMapping("/logout-all")
    @Operation(summary = "Logout everywhere", description = "Revokes all refresh tokens of the current user.")
    public ResponseEntity<ResponseDTO<?>> logoutAll(@AuthenticationPrincipal AppUser user) {
        authService.logoutAll(user);
        return ResponseEntity.ok(ResponseDTO.success(null));
    }

    @PostMapping("/link-google")
    @Operation(summary = "Link Google", description = "Links a Google account (ID token) to the current account. 409 GOOGLE_ALREADY_REGISTERED if that Google account belongs to another user; accounts are never merged.")
    public ResponseEntity<ResponseDTO<?>> linkGoogle(@AuthenticationPrincipal AppUser user, @Valid @RequestBody AuthDTO.GoogleLoginDTO dto) {
        authService.linkGoogle(user, dto);
        return ResponseEntity.ok(ResponseDTO.success(null));
    }

    @PostMapping("/link-telegram")
    @Operation(summary = "Link Telegram", description = "Links a Telegram account (Login Widget data) to the current email account. 409 TELEGRAM_ALREADY_REGISTERED if that Telegram already has an account; accounts are never merged.")
    public ResponseEntity<ResponseDTO<?>> linkTelegram(@AuthenticationPrincipal AppUser user, @Valid @RequestBody AuthDTO.TelegramLoginDTO dto) {
        authService.linkTelegram(user, dto);
        return ResponseEntity.ok(ResponseDTO.success(null));
    }
}
