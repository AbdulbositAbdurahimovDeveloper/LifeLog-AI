package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.AdminApiService;
import org.platform.life_log.service.contract.AdminAuditService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:30
 */
@Validated
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminStatsController {

    private final AdminApiService adminService;
    private final AdminAuditService auditService;

    @GetMapping("/stats")
    @Operation(summary = "AI usage statistics", description = "Admin only. Requests, tokens and cost for today, yesterday, this month, last month (and last month up to the same day), and all time (in the admin's time zone), the top users and a per-model breakdown.")
    public ResponseEntity<ResponseDTO<?>> stats(@AuthenticationPrincipal AppUser admin) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.stats(admin)));
    }

    @GetMapping("/stats/daily")
    @Operation(summary = "Daily AI usage", description = "Admin only. One item per day in the admin's time zone, empty days are zero. Defaults to the last 7 days (today included); at most 366 days, otherwise 400 VALIDATION_FAILED.")
    public ResponseEntity<ResponseDTO<?>> dailyStats(
            @AuthenticationPrincipal AppUser admin,
            @Parameter(description = "First day (inclusive), default: 6 days before 'to'", example = "2026-12-14") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Last day (inclusive), default: today", example = "2026-12-20") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.dailyStats(admin, from, to)));
    }

    @GetMapping("/people-counts")
    @Operation(summary = "People counts", description = "Admin only. Accounts by role, active today and joined in the last 7 days.")
    public ResponseEntity<ResponseDTO<?>> peopleCounts(@AuthenticationPrincipal AppUser admin) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.peopleCounts(admin)));
    }

    @GetMapping("/settings/free-pool")
    @Operation(summary = "Free pool", description = "Admin only. The shared daily token pool of all FREE-plan users and how much is used today.")
    public ResponseEntity<ResponseDTO<?>> freePool() {
        return ResponseEntity.ok(ResponseDTO.success(adminService.freePool()));
    }

    @PutMapping("/settings/free-pool")
    @Operation(summary = "Set free pool", description = "Admin only. Sets the shared daily token pool of FREE-plan users (0..9999999999).")
    public ResponseEntity<ResponseDTO<?>> setFreePool(@AuthenticationPrincipal AppUser admin, @Valid @RequestBody AdminDTO.FreePoolDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.setFreePool(admin, dto)));
    }

    @GetMapping("/audit")
    @Operation(summary = "Admin journal", description = "Admin only. All admin actions, newest first: users, AI model, prices and the free pool, from both the bot and the web. targetUserId is null for settings and for deleted users.")
    public ResponseEntity<ResponseDTO<?>> audit(
            @Parameter(description = "Page number (starts at 0)", example = "0") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1..100)", example = "20") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ResponseDTO.success(auditService.page(null, page, size)));
    }
}
