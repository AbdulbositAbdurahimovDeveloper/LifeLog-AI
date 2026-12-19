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
    @Operation(summary = "Register", description = "Creates a USER account with email and password (FREE plan) and returns an access and refresh token.")
    public ResponseEntity<ResponseDTO<?>> register(@Valid @RequestBody AuthDTO.RegisterDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.register(dto, request.getRemoteAddr())));
    }

    @PostMapping("/login")
    @Operation(summary = "Login", description = "Checks email and password and returns an access and refresh token.")
    public ResponseEntity<ResponseDTO<?>> login(@Valid @RequestBody AuthDTO.LoginDTO dto, HttpServletRequest request) {
        return ResponseEntity.ok(ResponseDTO.success(authService.login(dto, request.getRemoteAddr())));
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

    @PostMapping("/google")
    @Operation(summary = "Login with Google", description = "Verifies a Google ID token (signature, aud, iss, exp, email_verified) and signs in. A user with the same verified email gets the Google account linked; otherwise a USER account with the FREE plan is created.")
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
