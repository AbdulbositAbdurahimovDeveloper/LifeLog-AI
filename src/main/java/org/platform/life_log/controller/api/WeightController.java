package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.WeightDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.WeightService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:00
 */
@Validated
@RestController
@RequestMapping("/api/v1/weight")
@RequiredArgsConstructor
public class WeightController {

    private final WeightService weightService;

    @PostMapping
    @Operation(summary = "Log weight", description = "Records today's weight (25..300 kg), updates the profile weight and the daily target; returns the progress.")
    public ResponseEntity<ResponseDTO<?>> log(@AuthenticationPrincipal AppUser user, @Valid @RequestBody WeightDTO.LogDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(weightService.log(user, dto.getKg())));
    }

    @GetMapping
    @Operation(summary = "Weight history", description = "Measurements of the last N days, oldest first.")
    public ResponseEntity<ResponseDTO<?>> history(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Number of days (1..365)", example = "90") @RequestParam(defaultValue = "90") @Min(1) @Max(365) int days) {
        return ResponseEntity.ok(ResponseDTO.success(weightService.history(user, days)));
    }
}
