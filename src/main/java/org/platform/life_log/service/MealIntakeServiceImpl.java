package org.platform.life_log.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.exception.AiNotConfiguredException;
import org.platform.life_log.exception.AiUnavailableException;
import org.platform.life_log.exception.DailyLimitExceededException;
import org.platform.life_log.payload.records.StoredPhoto;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.contract.AttachmentService;
import org.platform.life_log.service.contract.MealAiService;
import org.platform.life_log.service.contract.MealIntakeService;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.mapper.MealCardRenderer;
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

    private final MealAiService mealAi;
    private final MealService mealService;
    private final AttachmentService attachmentService;
    private final MealCardRenderer cardRenderer;
    private final TelegramApi api;
    private final Msg msg;
    private final PlanService planService;
    private final DailyLimitService dailyLimit;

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
            render(u, chatId, placeholderId, stored, caption);
        } catch (RuntimeException e) {
            showError(u, chatId, placeholderId, e);
        }
    }

    @Override
    public void processText(AppUser u, long chatId, String text) {
        long placeholderId = api.sendMessage(chatId, msg.t("meal.analyzing"), null);
        try {
            render(u, chatId, placeholderId, List.of(), text);
        } catch (RuntimeException e) {
            showError(u, chatId, placeholderId, e);
        }
    }

    private void render(AppUser u, long chatId, long placeholderId, List<StoredPhoto> photos, String note) {
        List<Meal> meals = mealAi.draft(u, photos, note);
        if (meals.isEmpty()) {
            api.editMessageText(chatId, placeholderId, msg.t("meal.not_food"), null);
            return;
        }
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
