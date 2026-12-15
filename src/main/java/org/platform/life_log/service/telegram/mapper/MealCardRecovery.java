package org.platform.life_log.service.telegram.mapper;

import java.util.EnumSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.exception.AiNotConfiguredException;
import org.platform.life_log.exception.AiUnavailableException;
import org.platform.life_log.exception.DailyLimitExceededException;
import org.platform.life_log.exception.MealNotActiveException;
import org.platform.life_log.exception.MealNotFoundException;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 17:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MealCardRecovery {

    private static final Set<MealStatus> ACTIVE = EnumSet.of(MealStatus.DRAFT, MealStatus.SAVED);

    private final MealService mealService;
    private final MealCardRenderer cardRenderer;
    private final TelegramApi api;
    private final Msg msg;

    // "Tahlil qilinmoqda" xabari hech qachon qolib ketmasin: karta yoki yakuniy holat matni
    public void restore(
            AppUser u,
            long chatId,
            long messageId,
            long mealId) {
        try {
            Meal meal = mealService.get(u, mealId);
            if (ACTIVE.contains(meal.getStatus())) {
                RenderedCard card = cardRenderer.render(meal);
                api.editMessageText(
                        chatId,
                        messageId,
                        card.text(),
                        card.keyboard());
            } else {
                String key = meal.getStatus() == MealStatus.CANCELLED ? "meal.cancelled" : "meal.stale";
                close(chatId, messageId, key);
            }
        } catch (MealNotFoundException | MealNotActiveException e) {
            close(chatId, messageId, "meal.stale");
        } catch (RuntimeException e) {
            log.error("Card restore failed. mealId={}, error={}", mealId, e.getClass().getSimpleName());
            close(chatId, messageId, "meal.error");
        }
    }

    /** AI xatosini foydalanuvchi matniga aylantiradi; noma'lum xato faqat sinf nomi bilan logga yoziladi. */
    public String failure(long mealId, RuntimeException e) {
        if (e instanceof DailyLimitExceededException limit) {
            return msg.t(limit.reason() == DailyLimitExceededException.Reason.FREE_POOL
                    ? "ai.pool_reached"
                    : "ai.limit_reached");
        }
        if (e instanceof AiNotConfiguredException) {
            return msg.t("ai.not_configured");
        }
        if (e instanceof AiUnavailableException) {
            return msg.t("ai.unavailable");
        }
        log.error("Meal AI call failed. mealId={}, error={}", mealId, e.getClass().getSimpleName());
        return msg.t("meal.error");
    }

    private void close(long chatId, long messageId, String key) {
        try {
            api.editMessageText(
                    chatId,
                    messageId,
                    msg.t(key),
                    null);
        } catch (RuntimeException e) {
            log.error("Card close failed. error={}", e.getClass().getSimpleName());
        }
    }
}
