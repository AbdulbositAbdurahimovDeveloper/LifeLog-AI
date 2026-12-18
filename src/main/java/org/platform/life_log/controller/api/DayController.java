package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.DayDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.DailySummaryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 23:00
 */
@RestController
@RequestMapping("/api/v1/days")
@RequiredArgsConstructor
public class DayController {

    private final DailySummaryService summaries;

    @GetMapping("/today")
    @Operation(summary = "Today", description = "Today's saved meals and totals in the user's time zone.")
    public ResponseEntity<ResponseDTO<?>> today(@AuthenticationPrincipal AppUser user) {
        return ResponseEntity.ok(ResponseDTO.success(view(user, summaries.today(user))));
    }

    @GetMapping("/{date}")
    @Operation(summary = "Day", description = "Saved meals and totals of a day, with the nearest days that have meals for paging.")
    public ResponseEntity<ResponseDTO<?>> day(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Day, ISO format", example = "2026-12-17") @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ResponseDTO.success(view(user, date)));
    }

    @GetMapping("/week")
    @Operation(summary = "Week", description = "Seven daily summaries, oldest first, ending on the given day (default today).")
    public ResponseEntity<ResponseDTO<?>> week(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Last day of the week, ISO format; default today", example = "2026-12-17") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ResponseEntity.ok(ResponseDTO.success(summaries.week(user, end == null ? summaries.today(user) : end)));
    }

    private DayDTO.ResponseDTO view(AppUser user, LocalDate date) {
        return new DayDTO.ResponseDTO(
                summaries.day(user, date),
                summaries.previousDayWithMeals(user, date).orElse(null),
                summaries.nextDayWithMeals(user, date, summaries.today(user)).orElse(null));
    }
}
