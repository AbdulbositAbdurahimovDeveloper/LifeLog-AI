package org.platform.life_log.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Attachment;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.AiPurpose;
import org.platform.life_log.enums.InputKind;
import org.platform.life_log.enums.MealInputType;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.enums.MealType;
import org.platform.life_log.enums.QuestionType;
import org.platform.life_log.exception.InvalidAnswerException;
import org.platform.life_log.exception.NotFoodException;
import org.platform.life_log.payload.ai.ImageInput;
import org.platform.life_log.payload.ai.food.AiQuestion;
import org.platform.life_log.payload.ai.food.AnalysisContext;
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
import org.platform.life_log.service.meal.MealQuestions;
import org.platform.life_log.service.meal.MealTypeResolver;
import org.platform.life_log.utils.ImageShrinker;
import org.platform.life_log.utils.NumberInput;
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
    private static final String CURRENT_LIST = "Show the current food list of my meal.";
    private static final String ADDED = "The user adds to this meal: \"%s\". Append the added food as new items with "
            + "\"position\": null, even if a similar food is already in the list.";
    private static final String RENAMED = "The user says the food with \"position\": %d is actually \"%s\". Set its "
            + "name, canonical_name, per_100g and identification_confidence to that food, keep its position and grams.";
    private static final String REFRESH = " Return the full list: the other foods stay unchanged with their "
            + "\"position\". Write new \"questions\" for the whole list by the rules. If the user's words are not "
            + "food, return \"is_food\": false and \"items\": [].";
    private static final Set<MealStatus> ACTIVE = EnumSet.of(MealStatus.DRAFT, MealStatus.SAVED);

    private final FoodAnalyzer foodAnalyzer;
    private final AnalysisParser parser;
    private final MealService mealService;
    private final MealQuestions questions;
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

    @Override
    public Optional<AiQuestion> currentQuestion(Meal meal) {
        return questions.current(meal);
    }

    // Eskirgan: ovqat faol emas, savol kaliti mos emas yoki savolning taomi topilmaydi
    @Override
    public Optional<AiQuestion> activeQuestion(Meal meal, int key) {
        if (!ACTIVE.contains(meal.getStatus()) || MealAiService.questionKey(meal) != key) {
            return Optional.empty();
        }
        return currentQuestion(meal)
                .filter(q -> meal.getItems().stream().anyMatch(item -> item.getPosition() == q.itemIndex() + 1));
    }

    @Override
    public boolean needsAi(AiQuestion question) {
        return question.type() != QuestionType.GRAMS;
    }

    // AI chaqiruvi tranzaksiyadan tashqarida
    @Override
    public Meal answer(AppUser u, Meal meal, AiQuestion question, String answer) {
        long mealId = meal.getId();
        if (!needsAi(question)) {
            BigDecimal grams = NumberInput.grams(answer).orElseThrow(InvalidAnswerException::new);
            mealService.applyGrams(u, mealId, question.itemIndex() + 1, grams, false);
            return mealService.advanceQuestion(u, mealId);
        }
        int key = MealAiService.questionKey(meal);
        AnalysisOutcome outcome = foodAnalyzer.analyze(new AnalysisRequest(
                u,
                attachmentService.imagesForMeal(mealId),
                meal.getNote(),
                new AnalysisContext(questions.currentJson(meal), question.text() + ": " + answer),
                AiPurpose.CLARIFY,
                mealId));
        boolean usable = outcome.result().isFood() && !outcome.result().items().isEmpty();
        return usable
                ? mealService.applyAnswer(u, mealId, key, outcome)
                : mealService.advanceQuestion(u, mealId);
    }

    @Override
    public Meal renameItem(AppUser u, long mealId, int pos, String name) {
        Meal meal = mealService.get(u, mealId);
        AnalysisOutcome outcome = edited(u, meal, RENAMED.formatted(pos, name), AiPurpose.RENAME);
        return mealService.renameItem(u, mealId, pos, meal.getClarificationRound(), outcome);
    }

    @Override
    public Meal addItems(AppUser u, long mealId, String text) {
        Meal meal = mealService.get(u, mealId);
        AnalysisOutcome outcome = edited(u, meal, ADDED.formatted(text), AiPurpose.ANALYZE);
        return mealService.addItems(u, mealId, meal.getClarificationRound(), outcome);
    }

    /**
     * Tahrirdan keyin AI hozirgi ro'yxatni ko'rib yangi savollar beradi. Asl izoh va rasm yuborilmaydi: ularda
     * foydalanuvchi o'chirgan taomlar bo'lishi mumkin.
     */
    private AnalysisOutcome edited(AppUser u, Meal meal, String edit, AiPurpose purpose) {
        AnalysisContext context = new AnalysisContext(questions.currentJson(meal), edit + REFRESH);
        AnalysisOutcome outcome = foodAnalyzer.analyze(new AnalysisRequest(
                u,
                List.of(),
                CURRENT_LIST,
                context,
                purpose,
                meal.getId()));
        if (!outcome.result().isFood() || outcome.result().items().isEmpty()) {
            throw new NotFoodException();
        }
        return outcome;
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
