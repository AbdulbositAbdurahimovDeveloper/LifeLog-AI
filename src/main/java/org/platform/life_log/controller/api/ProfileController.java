package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.ProfileDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.ProfileApiService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:00
 */
@RestController
@RequestMapping("/api/v1/me")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileApiService profileService;

    @GetMapping("/profile")
    @Operation(summary = "Get profile", description = "Body data, goal, daily calorie target, time zone and reminder settings.")
    public ResponseEntity<ResponseDTO<?>> get(@AuthenticationPrincipal AppUser user) {
        return ResponseEntity.ok(ResponseDTO.success(profileService.get(user)));
    }

    @PatchMapping("/profile")
    @Operation(summary = "Update profile", description = "Only the sent fields change; the automatic calorie target is recalculated. manualTarget sets your own target (belowFloor tells if it is unsafely low); autoTarget=true returns to the automatic one. weightKg corrects the last weight entry; with weightIsNew=true it is logged as a new measurement. Ranges: age 5..100, height 100..250 cm, weight 25..300 kg, target 800..6000 kcal.")
    public ResponseEntity<ResponseDTO<?>> update(@AuthenticationPrincipal AppUser user, @Valid @RequestBody ProfileDTO.UpdateDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(profileService.update(user, dto)));
    }

    @GetMapping("/limits")
    @Operation(summary = "Plan and AI limit", description = "Effective plan, its expiry, the daily token limit and today's usage.")
    public ResponseEntity<ResponseDTO<?>> limits(@AuthenticationPrincipal AppUser user) {
        return ResponseEntity.ok(ResponseDTO.success(profileService.limits(user)));
    }
}
