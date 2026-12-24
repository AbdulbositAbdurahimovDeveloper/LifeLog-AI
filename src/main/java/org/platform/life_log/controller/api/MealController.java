package org.platform.life_log.controller.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.security.AiEndpoint;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.api.MealDTO;
import org.platform.life_log.payload.response.ResponseDTO;
import org.platform.life_log.service.contract.MealApiService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:30
 */
@RestController
@RequestMapping("/api/v1/meals")
@RequiredArgsConstructor
public class MealController {

    private final MealApiService mealService;

    @AiEndpoint
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Create meals from photos", description = "Analyzes 1..N photos (JPEG/PNG, up to 10 MB each, up to the plan's photo limit) with an optional caption and creates draft meal(s). A caption naming several meal times can produce several meals. 422 NOT_FOOD if no food is recognized, 429 when the daily AI limit is reached.")
    public ResponseEntity<ResponseDTO<?>> createFromPhotos(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Photos of the meal", example = "plov.jpg") @RequestParam("photos") List<MultipartFile> photos,
            @Parameter(description = "What the user says about the meal", example = "lunch, 2 portions") @RequestParam(value = "caption", required = false) String caption) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.create(user, photos, caption)));
    }

    @AiEndpoint
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Create meals from text", description = "Analyzes a text description and creates draft meal(s). 422 NOT_FOOD if no food is recognized.")
    public ResponseEntity<ResponseDTO<?>> createFromText(@AuthenticationPrincipal AppUser user, @Valid @RequestBody MealDTO.TextMealDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.create(user, List.of(), dto.getText())));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get meal", description = "A meal of the current user with items, totals and the pending question (if any).")
    public ResponseEntity<ResponseDTO<?>> get(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Meal id", example = "42") @PathVariable long id) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.get(user, id)));
    }

    @AiEndpoint
    @PostMapping("/{id}/answers")
    @Operation(summary = "Answer the pending question", description = "Send questionKey from currentQuestion and either optionIndex or text. A GRAMS question applies the grams directly; other answers re-run the AI. 409 MEAL_NOT_ACTIVE if the question is stale.")
    public ResponseEntity<ResponseDTO<?>> answer(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Meal id", example = "42") @PathVariable long id,
            @Valid @RequestBody MealDTO.AnswerDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.answer(user, id, dto)));
    }

    @PostMapping("/{id}/questions/{key}/skip")
    @Operation(summary = "Skip the pending question", description = "Moves on to the next question without answering.")
    public ResponseEntity<ResponseDTO<?>> skip(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Meal id", example = "42") @PathVariable long id,
            @Parameter(description = "currentQuestion.key", example = "0") @PathVariable int key) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.skipQuestion(user, id, key)));
    }

    @AiEndpoint
    @PatchMapping("/{id}/items/{position}")
    @Operation(summary = "Correct an item", description = "Send grams (1..5000) or name (re-estimated by the AI, questions are refreshed). Exactly one of them.")
    public ResponseEntity<ResponseDTO<?>> patchItem(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Meal id", example = "42") @PathVariable long id,
            @Parameter(description = "Item position (starts at 1)", example = "1") @PathVariable int position,
            @Valid @RequestBody MealDTO.ItemPatchDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.patchItem(user, id, position, dto)));
    }

    @AiEndpoint
    @PostMapping("/{id}/items")
    @Operation(summary = "Add food to the meal", description = "Analyzes the text and appends the recognized items and refreshes the questions. 422 NOT_FOOD if nothing is recognized.")
    public ResponseEntity<ResponseDTO<?>> addItems(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Meal id", example = "42") @PathVariable long id,
            @Valid @RequestBody MealDTO.AddItemDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.addItems(user, id, dto)));
    }

    @DeleteMapping("/{id}/items/{position}")
    @Operation(summary = "Remove an item", description = "Removes the item; positions of the remaining items are renumbered and their questions are kept. The last item cannot be removed (409 MEAL_LAST_ITEM): cancel the meal instead.")
    public ResponseEntity<ResponseDTO<?>> deleteItem(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Meal id", example = "42") @PathVariable long id,
            @Parameter(description = "Item position (starts at 1)", example = "1") @PathVariable int position) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.deleteItem(user, id, position)));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Change meal type", description = "BREAKFAST, LUNCH, DINNER or SNACK.")
    public ResponseEntity<ResponseDTO<?>> setMealType(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Meal id", example = "42") @PathVariable long id,
            @Valid @RequestBody MealDTO.MealTypeDTO dto) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.setMealType(user, id, dto)));
    }

    @PostMapping("/{id}/confirm")
    @Operation(summary = "Confirm the meal", description = "Saves the draft: it counts toward the day's totals.")
    public ResponseEntity<ResponseDTO<?>> confirm(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Meal id", example = "42") @PathVariable long id) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.confirm(user, id)));
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel the meal", description = "Cancels a draft (CANCELLED) or removes a saved meal from the history and the day's totals (DELETED).")
    public ResponseEntity<ResponseDTO<?>> cancel(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Meal id", example = "42") @PathVariable long id) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.cancel(user, id)));
    }

    @GetMapping("/{id}/photos")
    @Operation(summary = "Meal photos", description = "Temporary (10 minutes) download URLs of the meal's photos, in upload order.")
    public ResponseEntity<ResponseDTO<?>> photos(
            @AuthenticationPrincipal AppUser user,
            @Parameter(description = "Meal id", example = "42") @PathVariable long id) {
        return ResponseEntity.ok(ResponseDTO.success(mealService.photos(user, id)));
    }
}
