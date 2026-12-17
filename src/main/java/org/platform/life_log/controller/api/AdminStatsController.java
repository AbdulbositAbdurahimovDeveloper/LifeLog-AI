package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.AdminApiService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:30
 */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminStatsController {

    private final AdminApiService adminService;

    @GetMapping("/stats")
    @Operation(summary = "AI usage statistics", description = "Admin only. Requests, tokens and cost for today, this month and all time (in the admin's time zone), the top users and a per-model breakdown.")
    public ResponseEntity<ResponseDTO<?>> stats(@AuthenticationPrincipal AppUser admin) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.stats(admin)));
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
    public ResponseEntity<ResponseDTO<?>> setFreePool(@Valid @RequestBody AdminDTO.FreePoolDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.setFreePool(dto)));
    }
}
