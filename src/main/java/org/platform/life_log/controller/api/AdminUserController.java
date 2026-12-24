package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.api.ProfileDTO;
import org.platform.life_log.service.contract.AdminApiService;
import org.platform.life_log.service.contract.AdminUserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
public class
AdminUserController {

    private final AdminApiService adminService;
    private final AdminUserService userService;

    @GetMapping
    @Operation(summary = "List users", description = "Admin only. Filters (all optional): query (name, username, email or Telegram id, case-insensitive), role, plan (plan code), blocked. sort = createdAt|lastSeenAt|name with ,asc|,desc (default createdAt,desc).")
    public ResponseEntity<ResponseDTO<?>> list(
            @Parameter(description = "Page number (starts at 0)", example = "0") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1..100)", example = "20") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @Parameter(description = "Search text", example = "ali") @RequestParam(required = false) @Size(max = 100) String query,
            @Parameter(description = "Role filter") @RequestParam(required = false) Role role,
            @Parameter(description = "Plan code filter", example = "FREE") @RequestParam(required = false) @Size(max = 50) String plan,
            @Parameter(description = "Blocked filter") @RequestParam(required = false) Boolean blocked,
            @Parameter(description = "Sort", example = "createdAt,desc") @RequestParam(defaultValue = "createdAt,desc") @Size(max = 30) String sort) {
        return ResponseEntity.ok(ResponseDTO.success(userService.list(page, size, query, role, plan, blocked, sort)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get user", description = "Admin only. Full details: linked accounts, profile, AI usage, counts, block info. 404 USER_NOT_FOUND.")
    public ResponseEntity<ResponseDTO<?>> get(@Parameter(description = "User id", example = "7") @PathVariable long id) {
        return ResponseEntity.ok(ResponseDTO.success(userService.detail(id)));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Edit user", description = "Admin only. Only the sent fields change: firstName, lastName, username (blank clears), email. 409 EMAIL_TAKEN / USERNAME_TAKEN / USERNAME_FROM_TELEGRAM (the username of a Telegram user cannot be edited). A changed email becomes unverified.")
    public ResponseEntity<ResponseDTO<?>> update(
            @AuthenticationPrincipal AppUser admin,
            @Parameter(description = "User id", example = "7") @PathVariable long id,
            @Valid @RequestBody AdminDTO.UpdateUserDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(userService.update(admin, id, dto)));
    }

    @PatchMapping("/{id}/profile")
    @Operation(summary = "Edit user profile", description = "Admin only. Same body and rules as PATCH /me/profile; the calorie target is recalculated. Returns the updated profile.")
    public ResponseEntity<ResponseDTO<?>> profile(
            @AuthenticationPrincipal AppUser admin,
            @Parameter(description = "User id", example = "7") @PathVariable long id,
            @Valid @RequestBody ProfileDTO.UpdateDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(userService.updateProfile(admin, id, dto)));
    }

    @PutMapping("/{id}/block")
    @Operation(summary = "Block or unblock", description = "Admin only. blocked=true ends all sessions and denies login (403 ACCOUNT_BLOCKED); blocked=false restores the previous role. Cannot block yourself or an env admin (409 ILLEGAL_ROLE_CHANGE) or the last admin (409 LAST_ADMIN).")
    public ResponseEntity<ResponseDTO<?>> block(
            @AuthenticationPrincipal AppUser admin,
            @Parameter(description = "User id", example = "7") @PathVariable long id,
            @Valid @RequestBody AdminDTO.BlockDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(userService.setBlocked(admin, id, dto)));
    }

    @PostMapping("/{id}/revoke-sessions")
    @Operation(summary = "Sign the user out everywhere", description = "Admin only. Revokes all refresh tokens; already issued access tokens expire on their own (15 minutes).")
    public ResponseEntity<Void> revokeSessions(
            @AuthenticationPrincipal AppUser admin,
            @Parameter(description = "User id", example = "7") @PathVariable long id) {
        userService.revokeSessions(admin, id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete user", description = "Admin only. confirm must equal the user id (400 CONFIRMATION_REQUIRED). 409 CANNOT_DELETE_SELF, 409 CANNOT_DELETE_ADMIN (change the role to USER first). Deletes sessions, profile, meals, photos (also from storage), weight entries; AI usage logs are kept anonymized (user_id = NULL). 204.")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal AppUser admin,
            @Parameter(description = "User id", example = "7") @PathVariable long id,
            @Parameter(description = "Must equal the user id", example = "7") @RequestParam(required = false) String confirm) {
        userService.delete(admin, id, confirm);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/audit")
    @Operation(summary = "Admin action history", description = "Admin only. Latest admin actions on this user, newest first.")
    public ResponseEntity<ResponseDTO<?>> audit(
            @Parameter(description = "User id", example = "7") @PathVariable long id,
            @Parameter(description = "Page number (starts at 0)", example = "0") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size (1..100)", example = "20") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(ResponseDTO.success(userService.audit(id, page, size)));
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
            @AuthenticationPrincipal AppUser admin,
            @Parameter(description = "User id", example = "7") @PathVariable long id,
            @Valid @RequestBody AdminDTO.LimitDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.setLimit(admin, id, dto)));
    }

    @PutMapping("/{id}/plan")
    @Operation(summary = "Assign plan", description = "Admin only. planCode of an active plan; expiresAt=null means no expiry. 400 for an unknown plan.")
    public ResponseEntity<ResponseDTO<?>> plan(
            @AuthenticationPrincipal AppUser admin,
            @Parameter(description = "User id", example = "7") @PathVariable long id,
            @Valid @RequestBody AdminDTO.PlanDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.assignPlan(admin, id, dto)));
    }
}
