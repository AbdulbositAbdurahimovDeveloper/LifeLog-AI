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
import org.platform.life_log.exception.AiNotConfiguredException;
import org.platform.life_log.exception.AiUnavailableException;
import org.platform.life_log.exception.DailyLimitExceededException;
import org.platform.life_log.payload.ai.ImageInput;
import org.platform.life_log.payload.ai.food.AnalysisOutcome;
import org.platform.life_log.payload.ai.food.AnalysisRequest;
import org.platform.life_log.payload.ai.food.FoodItemEstimate;
import org.platform.life_log.payload.records.StoredPhoto;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.ai.food.AnalysisParser;
import org.platform.life_log.service.ai.food.FoodAnalyzer;
import org.platform.life_log.service.contract.AiUsageService;
import org.platform.life_log.service.contract.AttachmentService;
import org.platform.life_log.service.contract.MealIntakeService;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.service.meal.MealTypeResolver;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.mapper.MealCardRenderer;
import org.platform.life_log.utils.ImageShrinker;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:59
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MealIntakeServiceImpl implements MealIntakeService {

    private static final String JPEG = "image/jpeg";

    private final FoodAnalyzer foodAnalyzer;
    private final AnalysisParser parser;
    private final MealService mealService;
    private final AttachmentService attachmentService;
    private final AiUsageService usageService;
    private final MealCardRenderer cardRenderer;
    private final TelegramApi api;
    private final Msg msg;
    private final PlanService planService;
    private final DailyLimitService dailyLimit;
    private final AppProp appProp;
    private final Clock clock;

    @Override
    public void processPhotos(
            AppUser u,
            long chatId,
            String mediaGroupId,
            List<List<PhotoSize>> photos,
            String caption) {
        int allowed = planService.maxPhotosPerMessage(u);
        List<List<PhotoSize>> accepted = photos.size() > allowed ? photos.subList(0, allowed) : photos;
        if (accepted.size() < photos.size()) {
            api.sendMessage(chatId, msg.t("meal.photos_trimmed", String.valueOf(allowed)), null);
        }
        long placeholderId = api.sendMessage(chatId, msg.t("meal.analyzing"), null);
        try {
            // Limit tugagan bo'lsa rasm R2'ga yuklanmaydi (FoodAnalyzer ham tekshiradi, lekin u saqlashdan keyin)
            dailyLimit.requireBudget(u);
            List<StoredPhoto> stored = accepted.stream()
                    .map(sizes -> attachmentService.storeTelegramPhoto(u, sizes, mediaGroupId))
                    .toList();
            List<ImageInput> images = stored.stream()
                    .map(photo -> new ImageInput(ImageShrinker.shrink(photo.bytes(), appProp.getAi().getImageMaxSide()), JPEG))
                    .toList();
            List<Attachment> attachments = stored.stream()
                    .map(StoredPhoto::attachment)
                    .toList();
            analyzeAndRender(
                    u,
                    chatId,
                    placeholderId,
                    images,
                    attachments,
                    caption,
                    MealInputType.PHOTO);
        } catch (RuntimeException e) {
            showError(u, chatId, placeholderId, e);
        }
    }

    @Override
    public void processText(AppUser u, long chatId, String text) {
        long placeholderId = api.sendMessage(chatId, msg.t("meal.analyzing"), null);
        try {
            analyzeAndRender(
                    u,
                    chatId,
                    placeholderId,
                    List.of(),
                    List.of(),
                    text,
                    MealInputType.TEXT);
        } catch (RuntimeException e) {
            showError(u, chatId, placeholderId, e);
        }
    }

    // AI chaqiruvi tranzaksiyadan tashqarida
    private void analyzeAndRender(
            AppUser u,
            long chatId,
            long placeholderId,
            List<ImageInput> images,
            List<Attachment> attachments,
            String note,
            MealInputType inputType) {
        AnalysisOutcome outcome = foodAnalyzer.analyze(new AnalysisRequest(
                u,
                images,
                note,
                null,
                AiPurpose.ANALYZE,
                null));
        if (!outcome.result().isFood()) {
            api.editMessageText(chatId, placeholderId, msg.t("meal.not_food"), null);
            return;
        }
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
        for (int i = 0; i < meals.size(); i++) {
            RenderedCard card = cardRenderer.render(meals.get(i));
            long messageId = placeholderId;
            if (i == 0) {
                api.editMessageText(chatId, placeholderId, card.text(), card.keyboard());
            } else {
                messageId = api.sendMessage(chatId, card.text(), card.keyboard());
            }
            mealService.setBotMessageId(u, meals.get(i).getId(), messageId);
        }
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

    private void showError(AppUser u, long chatId, long placeholderId, RuntimeException e) {
        api.editMessageText(chatId, placeholderId, msg.t(errorKey(u, e)), null);
    }

    private String errorKey(AppUser u, RuntimeException e) {
        if (e instanceof DailyLimitExceededException limit) {
            return limit.reason() == DailyLimitExceededException.Reason.FREE_POOL
                    ? "ai.pool_reached"
                    : "ai.limit_reached";
        }
        if (e instanceof AiNotConfiguredException) {
            return "ai.not_configured";
        }
        if (e instanceof AiUnavailableException) {
            return "ai.unavailable";
        }
        log.error(
                "Meal intake failed. userId={}, error={}",
                u.getId(),
                e.getClass().getSimpleName());
        return "meal.error";
    }
}
