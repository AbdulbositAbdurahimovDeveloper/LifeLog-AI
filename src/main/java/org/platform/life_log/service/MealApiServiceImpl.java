package org.platform.life_log.service;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.exception.NotFoodException;
import org.platform.life_log.mapper.MealMapper;
import org.platform.life_log.payload.ai.food.AiQuestion;
import org.platform.life_log.payload.api.MealDTO;
import org.platform.life_log.payload.records.StoredPhoto;
import org.platform.life_log.service.contract.AttachmentService;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.contract.MealAiService;
import org.platform.life_log.service.contract.MealApiService;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.contract.PlanService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 22:30
 */
@Service
@RequiredArgsConstructor
public class MealApiServiceImpl implements MealApiService {

    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png");
    private static final Duration PHOTO_URL_TTL = Duration.ofMinutes(10);

    private final MealService mealService;
    private final MealAiService mealAi;
    private final AttachmentService attachmentService;
    private final DailyLimitService dailyLimit;
    private final PlanService planService;
    private final MealMapper mapper;
    private final Clock clock;

    @Override
    public List<MealDTO.ResponseDTO> create(AppUser u, List<MultipartFile> photos, String text) {
        if (photos.isEmpty() && (text == null || text.isBlank())) {
            throw badRequest();
        }
        // Limit tugagan bo'lsa rasm R2'ga yuklanmaydi (FoodAnalyzer ham tekshiradi, lekin u saqlashdan keyin)
        dailyLimit.requireBudget(u);
        int allowed = planService.maxPhotosPerMessage(u);
        if (photos.size() > allowed) {
            throw new ErrorMessageException("TOO_MANY_PHOTOS", HttpStatus.BAD_REQUEST, allowed);
        }
        photos.forEach(this::requireImage);
        List<StoredPhoto> stored = photos.stream().map(p -> attachmentService.storeUpload(u, bytesOf(p))).toList();
        List<Meal> meals = mealAi.draft(u, stored, text);
        if (meals.isEmpty()) {
            throw new NotFoodException();
        }
        return mapper.toDTO(meals, mealAi);
    }

    @Override
    public MealDTO.ResponseDTO get(AppUser u, long id) {
        return mapper.toDTO(mealService.get(u, id), mealAi);
    }

    @Override
    public MealDTO.ResponseDTO answer(AppUser u, long id, MealDTO.AnswerDTO dto) {
        Meal meal = mealService.get(u, id);
        AiQuestion question = activeQuestion(meal, dto.getQuestionKey());
        String answer = dto.getOptionIndex() != null ? option(question, dto.getOptionIndex()) : dto.getText();
        if (answer == null || answer.isBlank()) {
            throw new ErrorMessageException("INVALID_ANSWER", HttpStatus.BAD_REQUEST);
        }
        return mapper.toDTO(mealAi.answer(u, meal, question, answer.trim()), mealAi);
    }

    @Override
    public MealDTO.ResponseDTO skipQuestion(AppUser u, long id, int questionKey) {
        activeQuestion(mealService.get(u, id), questionKey);
        return mapper.toDTO(mealService.advanceQuestion(u, id), mealAi);
    }

    @Override
    public MealDTO.ResponseDTO patchItem(AppUser u, long id, int position, MealDTO.ItemPatchDTO dto) {
        boolean byGrams = dto.getGrams() != null;
        boolean byName = dto.getName() != null && !dto.getName().isBlank();
        if (byGrams == byName) {
            throw badRequest();
        }
        requireItem(mealService.get(u, id), position);
        Meal meal = byGrams
                ? mealService.applyGrams(u, id, position, dto.getGrams(), true)
                : mealAi.renameItem(u, id, position, dto.getName().trim());
        return mapper.toDTO(meal, mealAi);
    }

    @Override
    public MealDTO.ResponseDTO addItems(AppUser u, long id, MealDTO.AddItemDTO dto) {
        mealService.get(u, id);
        return mapper.toDTO(mealAi.addItems(u, id, dto.getText().trim()), mealAi);
    }

    @Override
    public MealDTO.ResponseDTO deleteItem(AppUser u, long id, int position) {
        requireItem(mealService.get(u, id), position);
        return mapper.toDTO(mealService.removeItem(u, id, position), mealAi);
    }

    @Override
    public MealDTO.ResponseDTO setMealType(AppUser u, long id, MealDTO.MealTypeDTO dto) {
        return mapper.toDTO(mealService.changeType(u, id, dto.getMealType()), mealAi);
    }

    @Override
    public MealDTO.ResponseDTO confirm(AppUser u, long id) {
        return mapper.toDTO(mealService.confirm(u, id), mealAi);
    }

    @Override
    public MealDTO.ResponseDTO cancel(AppUser u, long id) {
        MealStatus status = mealService.get(u, id).getStatus();
        boolean saved = status == MealStatus.SAVED || status == MealStatus.DELETED;
        return mapper.toDTO(saved ? mealService.delete(u, id) : mealService.cancel(u, id), mealAi);
    }

    @Override
    public List<MealDTO.PhotoDTO> photos(AppUser u, long id) {
        mealService.get(u, id);
        Instant expiresAt = Instant.now(clock).plus(PHOTO_URL_TTL);
        return attachmentService.presignedUrls(id, PHOTO_URL_TTL).stream()
                .map(url -> new MealDTO.PhotoDTO(url, expiresAt))
                .toList();
    }

    // Eskirgan kalit yoki faol bo'lmagan ovqat: MEAL_NOT_ACTIVE
    private AiQuestion activeQuestion(Meal meal, int key) {
        return mealAi.activeQuestion(meal, key)
                .orElseThrow(() -> new ErrorMessageException("MEAL_NOT_ACTIVE", HttpStatus.CONFLICT));
    }

    private String option(AiQuestion question, int index) {
        if (index >= question.options().size()) {
            throw new ErrorMessageException("INVALID_ANSWER", HttpStatus.BAD_REQUEST);
        }
        return question.options().get(index);
    }

    // AI chaqirilmasdan oldin: yo'q taom uchun pul sarflanmasin
    private void requireItem(Meal meal, int position) {
        if (meal.getItems().stream().noneMatch(item -> item.getPosition() == position)) {
            throw badRequest();
        }
    }

    private void requireImage(MultipartFile file) {
        if (!IMAGE_TYPES.contains(file.getContentType())) {
            throw new ErrorMessageException("UNSUPPORTED_IMAGE", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
        }
    }

    private byte[] bytesOf(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw badRequest();
        }
    }

    private ErrorMessageException badRequest() {
        return new ErrorMessageException("REQUEST_INVALID", HttpStatus.BAD_REQUEST);
    }
}
