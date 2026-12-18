package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.AdminApiService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminApiService adminService;

    @GetMapping
    @Operation(summary = "List users", description = "Admin only. All accounts, newest first.")
    public ResponseEntity<ResponseDTO<?>> list(
            @Parameter(description = "Page number (starts at 0)", example = "0") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1..100)", example = "20") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.users(page, size)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user", description = "Admin only.")
    public ResponseEntity<ResponseDTO<?>> get(@Parameter(description = "User id", example = "7") @PathVariable long id) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.user(id)));
    }

    @PatchMapping("/{id}/role")
    @Operation(summary = "Change role", description = "Admin only. USER, ADMIN or BLOCKED. 409 ILLEGAL_ROLE_CHANGE for env admins and for the last admin.")
    public ResponseEntity<ResponseDTO<?>> role(
            @AuthenticationPrincipal AppUser admin,
            @Parameter(description = "User id", example = "7") @PathVariable long id,
            @Valid @RequestBody AdminDTO.RoleDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.changeRole(admin, id, dto)));
    }

    @PutMapping("/{id}/limit")
    @Operation(summary = "Set personal daily token limit", description = "Admin only. limit=null removes the personal limit (the plan limit applies).")
    public ResponseEntity<ResponseDTO<?>> limit(
            @Parameter(description = "User id", example = "7") @PathVariable long id,
            @Valid @RequestBody AdminDTO.LimitDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.setLimit(id, dto)));
    }

    @PutMapping("/{id}/plan")
    @Operation(summary = "Assign plan", description = "Admin only. planCode of an active plan; expiresAt=null means no expiry. 400 for an unknown plan.")
    public ResponseEntity<ResponseDTO<?>> plan(
            @Parameter(description = "User id", example = "7") @PathVariable long id,
            @Valid @RequestBody AdminDTO.PlanDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.assignPlan(id, dto)));
    }
}
