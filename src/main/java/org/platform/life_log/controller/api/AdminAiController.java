package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.api.AdminDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.AdminApiService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/v1/admin/ai")
@RequiredArgsConstructor
public class AdminAiController {

    private final AdminApiService adminService;

    @GetMapping
    @Operation(summary = "AI model status", description = "Admin only. The active model, the candidate (if any) and whether the candidate passed the test.")
    public ResponseEntity<ResponseDTO<?>> status() {
        return ResponseEntity.ok(ResponseDTO.success(adminService.aiStatus()));
    }

    @GetMapping("/providers")
    @Operation(summary = "AI providers", description = "Admin only.")
    public ResponseEntity<ResponseDTO<?>> providers() {
        return ResponseEntity.ok(ResponseDTO.success(Arrays.asList(AiProvider.values())));
    }

    @GetMapping("/providers/{provider}/models")
    @Operation(summary = "Provider models", description = "Admin only. Loads the provider's image-capable chat models (8 per page). Pass query to filter by name. 502 AI_PROVIDER_ERROR if the provider fails.")
    public ResponseEntity<ResponseDTO<?>> models(
            @AuthenticationPrincipal AppUser admin,
            @Parameter(description = "Provider", example = "OPENAI") @PathVariable AiProvider provider,
            @Parameter(description = "Name filter", example = "gpt") @RequestParam(required = false) String query,
            @Parameter(description = "Page number (starts at 0)", example = "0") @RequestParam(defaultValue = "0") @Min(0) int page) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.models(admin, provider, query, page)));
    }

    @PutMapping("/candidate")
    @Operation(summary = "Set candidate model", description = "Admin only. The model must exist in the provider's catalog (400 otherwise). It is used only in test mode until activated.")
    public ResponseEntity<ResponseDTO<?>> candidate(@AuthenticationPrincipal AppUser admin, @Valid @RequestBody AdminDTO.CandidateDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.setCandidate(admin, dto)));
    }

    @PostMapping("/test-mode/start")
    @Operation(summary = "Start test mode", description = "Admin only. The admin's own requests use the candidate model. 409 ILLEGAL_STATE without a candidate.")
    public ResponseEntity<ResponseDTO<?>> startTest(@AuthenticationPrincipal AppUser admin) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.startTest(admin)));
    }

    @PostMapping("/test-mode/stop")
    @Operation(summary = "Stop test mode", description = "Admin only.")
    public ResponseEntity<ResponseDTO<?>> stopTest(@AuthenticationPrincipal AppUser admin) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.stopTest(admin)));
    }

    @PutMapping("/prices")
    @Operation(summary = "Set candidate price", description = "Admin only. USD per 1M tokens (0..1000) for the tested candidate. 409 ILLEGAL_STATE if there is no tested candidate.")
    public ResponseEntity<ResponseDTO<?>> prices(@AuthenticationPrincipal AppUser admin, @Valid @RequestBody AdminDTO.PriceDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.setPrice(admin, dto)));
    }

    @PostMapping("/activate")
    @Operation(summary = "Activate the candidate", description = "Admin only. Makes the tested candidate the active model for everyone. 409 PRICE_REQUIRED if its price is unknown, 409 ILLEGAL_STATE if it was not tested.")
    public ResponseEntity<ResponseDTO<?>> activate(@AuthenticationPrincipal AppUser admin) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.activate(admin)));
    }

    @DeleteMapping("/candidate")
    @Operation(summary = "Drop the candidate", description = "Admin only. Removes the candidate and stops test mode.")
    public ResponseEntity<ResponseDTO<?>> cancel(@AuthenticationPrincipal AppUser admin) {
        return ResponseEntity.ok(ResponseDTO.success(adminService.cancelCandidate(admin)));
    }
}
