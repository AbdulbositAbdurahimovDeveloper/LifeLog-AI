package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AnnouncementAudience;
import org.platform.life_log.payload.api.NotificationDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.AdminNotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 19:11
 */
@RestController
@RequestMapping("/api/v1/admin/notifications")
@RequiredArgsConstructor
public class AdminNotificationController {

    private final AdminNotificationService notificationService;

    @GetMapping("/reach")
    @Operation(summary = "Announcement reach", description = "Admin only. How many users and devices an announcement would reach right now. Sends nothing.")
    public ResponseEntity<ResponseDTO<?>> reach(
            @AuthenticationPrincipal AppUser admin,
            @Parameter(description = "ME: only you, ALL: everyone signed in to the site or app") @RequestParam AnnouncementAudience audience) {
        return ResponseEntity.ok(ResponseDTO.success(notificationService.reach(admin, audience)));
    }

    @PostMapping("/draft")
    @Operation(summary = "Write an announcement with AI", description = "Admin only. Sends nothing and saves nothing. With a prompt the AI writes the final title and body; without it the text comes back unchanged (aiUsed=false). 400 if all fields are empty, 503 AI_NOT_CONFIGURED, 502 AI_UNAVAILABLE.")
    public ResponseEntity<ResponseDTO<?>> draft(
            @AuthenticationPrincipal AppUser admin,
            @Valid @RequestBody NotificationDTO.DraftDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(notificationService.draft(admin, dto)));
    }

    @PostMapping
    @Operation(summary = "Send an announcement", description = "Admin only. Saves it to the notification list and pushes it to devices in the background. audience=ME sends only to you (test), ALL to everyone signed in to the site or app; it cannot be recalled. link is a page of the site, for example /today.")
    public ResponseEntity<ResponseDTO<?>> announce(
            @AuthenticationPrincipal AppUser admin,
            @Valid @RequestBody NotificationDTO.AnnounceDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(notificationService.announce(admin, dto)));
    }
}
