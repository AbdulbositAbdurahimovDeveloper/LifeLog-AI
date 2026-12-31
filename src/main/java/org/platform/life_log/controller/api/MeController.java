package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.filter.JwtFilter;
import org.platform.life_log.payload.api.AuthDTO;
import org.platform.life_log.payload.api.PushTokenDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.AuthService;
import org.platform.life_log.service.contract.PushTokenService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:00
 */
@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class MeController {

    private final AuthService authService;
    private final PushTokenService pushTokens;

    @GetMapping
    @Operation(summary = "Current user", description = "Account, linked login methods, effective plan and today's token usage. pushTokenRequired = true: this device should send its push token to PUT /me/push-token.")
    public ResponseEntity<ResponseDTO<?>> me(
            @AuthenticationPrincipal AppUser user,
            @Parameter(hidden = true) @RequestAttribute(name = JwtFilter.SESSION_ATTRIBUTE, required = false) UUID sessionId) {
        return ResponseEntity.ok(ResponseDTO.success(authService.me(user, sessionId)));
    }

    @PutMapping("/push-token")
    @Operation(summary = "Save push token", description = "Saves or refreshes the Firebase token of this device (login session). Send it when GET /me returns pushTokenRequired = true, or when Firebase issues a new token.")
    public ResponseEntity<ResponseDTO<?>> savePushToken(
            @AuthenticationPrincipal AppUser user,
            @Parameter(hidden = true) @RequestAttribute(name = JwtFilter.SESSION_ATTRIBUTE, required = false) UUID sessionId,
            @Valid @RequestBody PushTokenDTO.SaveDTO dto) {
        pushTokens.save(user, sessionId, dto);
        return ResponseEntity.ok(ResponseDTO.success(null));
    }

    @DeleteMapping("/push-token")
    @Operation(summary = "Delete push token", description = "Turns push notifications off on this device only. Logout does this by itself.")
    public ResponseEntity<ResponseDTO<?>> deletePushToken(
            @Parameter(hidden = true) @RequestAttribute(name = JwtFilter.SESSION_ATTRIBUTE, required = false) UUID sessionId) {
        pushTokens.delete(sessionId);
        return ResponseEntity.ok(ResponseDTO.success(null));
    }

    @PostMapping("/credentials")
    @Operation(summary = "Add email and password", description = "For accounts created through Telegram: emails a verification code; email and password are saved after it is confirmed. If the email is already verified, the password is set at once.")
    public ResponseEntity<ResponseDTO<?>> credentials(@AuthenticationPrincipal AppUser user, @Valid @RequestBody AuthDTO.CredentialsDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(authService.setCredentials(user, dto)));
    }

    @PostMapping("/credentials/verify")
    @Operation(summary = "Confirm email", description = "Confirms the email from POST /credentials with the code and saves the email and password.")
    public ResponseEntity<ResponseDTO<?>> verifyCredentials(@AuthenticationPrincipal AppUser user, @Valid @RequestBody AuthDTO.CodeDTO dto) {
        authService.confirmCredentials(user, dto);
        return ResponseEntity.ok(ResponseDTO.success(null));
    }

    @PostMapping("/password")
    @Operation(summary = "Change password", description = "Changes the password and revokes all sessions (refresh tokens).")
    public ResponseEntity<ResponseDTO<?>> password(@AuthenticationPrincipal AppUser user, @Valid @RequestBody AuthDTO.PasswordDTO dto) {
        authService.changePassword(user, dto);
        return ResponseEntity.ok(ResponseDTO.success(null));
    }
}
