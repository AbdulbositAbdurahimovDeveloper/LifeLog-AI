package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:09
 */
@Validated
@RestController
@RequestMapping("/api/v1/me/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "List notifications", description = "Notifications of the current user, newest first.")
    public ResponseEntity<ResponseDTO<?>> list(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Page number (starts at 0)", example = "0") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1..100)", example = "20") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ResponseDTO.success(notificationService.list(user, page, size)));
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Unread count", description = "How many notifications are not read yet.")
    public ResponseEntity<ResponseDTO<?>> unreadCount(@AuthenticationPrincipal AppUser user) {
        return ResponseEntity.ok(ResponseDTO.success(notificationService.unreadCount(user)));
    }

    @PostMapping("/read")
    @Operation(summary = "Mark all as read", description = "Marks every unread notification of the current user as read.")
    public ResponseEntity<ResponseDTO<?>> markAllRead(@AuthenticationPrincipal AppUser user) {
        notificationService.markAllRead(user);
        return ResponseEntity.ok(ResponseDTO.success(null));
    }
}
