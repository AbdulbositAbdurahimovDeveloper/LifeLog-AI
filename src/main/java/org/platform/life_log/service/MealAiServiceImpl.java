package org.platform.life_log.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Attachment;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.AiPurpose;
import org.platform.life_log.enums.InputKind;
import org.platform.life_log.enums.MealInputType;
import org.platform.life_log.enums.MealType;
import org.platform.life_log.payload.ai.ImageInput;
import org.platform.life_log.payload.ai.food.AnalysisOutcome;
import org.platform.life_log.payload.ai.food.AnalysisRequest;
import org.platform.life_log.payload.ai.food.FoodItemEstimate;
import org.platform.life_log.payload.records.StoredPhoto;
import org.platform.life_log.service.ai.food.AnalysisParser;
import org.platform.life_log.service.ai.food.FoodAnalyzer;
import org.platform.life_log.service.contract.AiUsageService;
import org.platform.life_log.service.contract.AttachmentService;
import org.platform.life_log.service.contract.MealAiService;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.meal.MealTypeResolver;
import org.platform.life_log.utils.ImageShrinker;
import org.springframework.stereotype.Service;

/**
 * Created by: Abdulbosit
 * DateTime: 12/17/26 19:45
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MealAiServiceImpl implements MealAiService {

    private static final String JPEG = "image/jpeg";

    private final FoodAnalyzer foodAnalyzer;
    private final AnalysisParser parser;
    private final MealService mealService;
    private final AttachmentService attachmentService;
    private final AiUsageService usageService;
    private final AppProp appProp;
    private final Clock clock;

    // AI chaqiruvi tranzaksiyadan tashqarida
    @Override
    public List<Meal> draft(AppUser u, List<StoredPhoto> photos, String note) {
        List<ImageInput> images = photos.stream()
                .map(photo -> new ImageInput(ImageShrinker.shrink(photo.bytes(), appProp.getAi().getImageMaxSide()), JPEG))
                .toList();
        List<Attachment> attachments = photos.stream().map(StoredPhoto::attachment).toList();
        AnalysisOutcome outcome = foodAnalyzer.analyze(new AnalysisRequest(
                u,
                images,
                note,
                null,
                AiPurpose.ANALYZE,
                null));
        if (!outcome.result().isFood()) {
            return List.of();
        }
        MealInputType inputType = photos.isEmpty() ? MealInputType.TEXT : MealInputType.PHOTO;
        MealInputType type = outcome.result().kind() == InputKind.LABEL ? MealInputType.LABEL : inputType;
        Instant now = Instant.now(clock);
        MealType byClock = MealTypeResolver.resolve(now.atZone(ZoneId.of(u.getTimezone())).toLocalTime());
        // Avval hamma ovqat yaratiladi: biri xato bersa, karta ko'rsatilmagan bo'ladi (qoralama o'zi eskiradi)
        List<Meal> meals = new ArrayList<>();
        byMealType(outcome, byClock, attachments.isEmpty()).forEach((mealType, part) -> meals.add(
                mealService.createDraft(
                        u,
                        type,
                        note,
                        part,
                        mealType,
                        now)));
        attachmentService.linkToMeal(meals.get(0), attachments);
        linkUsage(outcome, meals.get(0));
        return meals;
    }

    /**
     * Foydalanuvchi bir xabarda bir necha ovqatni aytgan bo'lsa ("nonushtaga ..., obedga ...") har biri alohida
     * ovqat bo'ladi, o'z taomlari va savollari bilan. Vaqt aytilmagan taom yuborilgan vaqtdagi ovqatga qo'shiladi.
     * Rasm bitta ovqatga bog'lanadi, shuning uchun rasmli xabar bo'linmaydi (split=false).
     */
    private Map<MealType, AnalysisOutcome> byMealType(AnalysisOutcome outcome, MealType byClock, boolean split) {
        List<FoodItemEstimate> items = outcome.result().items();
        Map<MealType, List<Integer>> groups = new EnumMap<>(MealType.class);
        for (int i = 0; i < items.size(); i++) {
            MealType said = items.get(i).mealType();
            groups.computeIfAbsent(said == null ? byClock : said, key -> new ArrayList<>()).add(i);
        }
        if (groups.size() == 1) {
            return Map.of(groups.keySet().iterator().next(), outcome);
        }
        if (!split) {
            return Map.of(byClock, outcome);
        }
        Map<MealType, AnalysisOutcome> parts = new EnumMap<>(MealType.class);
        try {
            groups.forEach((mealType, indexes) -> parts.put(
                    mealType,
                    new AnalysisOutcome(parser.subset(outcome.result(), indexes), outcome.model())));
        } catch (RuntimeException e) {
            log.warn("Meal split failed, keeping one meal. error={}", e.getClass().getSimpleName());
            return Map.of(byClock, outcome);
        }
        return parts;
    }

    /**
     * AI chaqiruvi ovqatdan oldin yoziladi (ovqat AI javobidan yasaladi): endi u birinchi ovqatga bog'lanadi.
     * Bo'lingan ovqatlar shu bilan bir vaqtda va bir xil matn bilan yaratiladi. Xato hisobni buzadi, kartani emas.
     */
    private void linkUsage(AnalysisOutcome outcome, Meal meal) {
        try {
            usageService.linkToMeal(outcome.usageIds(), meal.getId());
        } catch (RuntimeException e) {
            log.warn("Usage link failed. mealId={}, error={}", meal.getId(), e.getClass().getSimpleName());
        }
    }
}
