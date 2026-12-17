package org.platform.life_log.service;

import java.time.ZoneId;
import java.util.Map;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.QuestionType;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.exception.InvalidAnswerException;
import org.platform.life_log.exception.MealNotActiveException;
import org.platform.life_log.exception.MealNotFoundException;
import org.platform.life_log.payload.ai.food.AiQuestion;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.contract.MealAiService;
import org.platform.life_log.service.contract.MealAnswerService;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.mapper.MealCardRecovery;
import org.platform.life_log.service.telegram.mapper.MealChangeFormatter;
import org.platform.life_log.service.telegram.mapper.MealCardRenderer;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.NumberInput;
import org.springframework.stereotype.Service;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 14:30
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MealAnswerServiceImpl implements MealAnswerService {

    private final MealService mealService;
    private final MealAiService mealAi;
    private final MealCardRenderer cardRenderer;
    private final MealCardRecovery recovery;
    private final MealChangeFormatter changes;
    private final DailySummaryService summaryService;
    private final UserStateService userStateService;
    private final TelegramApi api;
    private final Msg msg;

    private record Active(Meal meal, AiQuestion question) {
    }

    @Override
    public String option(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int qIdx,
            int optIdx) {
        return guarded(() -> {
            Active active = active(u, mealId, qIdx);
            if (active == null || optIdx < 0 || optIdx >= active.question().options().size()) {
                return msg.t("meal.stale");
            }
            return answer(
                    u,
                    chatId,
                    messageId,
                    active,
                    active.question().options().get(optIdx));
        });
    }

    @Override
    public String skip(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int qIdx) {
        return guarded(() -> {
            if (active(u, mealId, qIdx) == null) {
                return msg.t("meal.stale");
            }
            show(chatId, messageId, mealService.advanceQuestion(u, mealId));
            return null;
        });
    }

    @Override
    public String prompt(
            AppUser u,
            long chatId,
            long mealId,
            int qIdx) {
        return guarded(() -> {
            Active active = active(u, mealId, qIdx);
            if (active == null) {
                return msg.t("meal.stale");
            }
            userStateService.set(u, UserState.MEAL_ANSWER, Map.of("mealId", mealId, "q", qIdx));
            api.sendMessage(chatId, msg.t("meal.answer_prompt", active.question().text()), null);
            return null;
        });
    }

    @Override
    public String typed(
            AppUser u,
            long chatId,
            long mealId,
            int qIdx,
            String text) {
        return guarded(() -> {
            Active active = active(u, mealId, qIdx);
            Long messageId = active == null ? null : active.meal().getBotMessageId();
            if (messageId == null) {
                userStateService.clear(u);
                return msg.t("meal.stale");
            }
            // Noto'g'ri raqamda holat saqlanadi: foydalanuvchi qayta yozadi
            if (active.question().type() == QuestionType.GRAMS && NumberInput.grams(text).isEmpty()) {
                return msg.t("input.invalid_number");
            }
            userStateService.clear(u);
            return answer(
                    u,
                    chatId,
                    messageId,
                    active,
                    text);
        });
    }

    @Override
    public String confirm(
            AppUser u,
            long chatId,
            long messageId,
            long mealId) {
        return guarded(() -> {
            Meal meal = mealService.confirm(u, mealId);
            api.editHtml(chatId, messageId, savedText(u, meal), null);
            return null;
        });
    }

    @Override
    public String confirmFromSummary(
            AppUser u,
            long chatId,
            long mealId) {
        return guarded(() -> {
            Meal meal = mealService.confirm(u, mealId);
            if (meal.getBotMessageId() != null) {
                try {
                    api.editHtml(chatId, meal.getBotMessageId(), savedText(u, meal), null);
                } catch (RuntimeException e) {
                    log.warn("Card update failed. mealId={}, error={}", mealId, e.getClass().getSimpleName());
                }
            }
            return msg.t("meal.saved");
        });
    }

    @Override
    public String cancel(
            AppUser u,
            long chatId,
            long messageId,
            long mealId) {
        return guarded(() -> {
            Meal meal = mealService.cancel(u, mealId);
            api.editHtml(chatId, messageId, cancelledText(u, meal), null);
            return null;
        });
    }

    private String answer(
            AppUser u,
            long chatId,
            long messageId,
            Active active,
            String text) {
        if (!mealAi.needsAi(active.meal(), active.question())) {
            return apply(u, chatId, messageId, active, text);
        }
        long mealId = active.meal().getId();
        close(chatId, messageId, msg.t("meal.analyzing"));
        try {
            return apply(u, chatId, messageId, active, text);
        } catch (MealNotActiveException | MealNotFoundException e) {
            recovery.restore(
                    u,
                    chatId,
                    messageId,
                    mealId);
            return msg.t("meal.stale");
        } catch (RuntimeException e) {
            recovery.restore(
                    u,
                    chatId,
                    messageId,
                    mealId);
            return recovery.failure(mealId, e);
        }
    }

    private String apply(
            AppUser u,
            long chatId,
            long messageId,
            Active active,
            String text) {
        try {
            show(chatId, messageId, mealAi.answer(u, active.meal(), active.question(), text));
            return null;
        } catch (InvalidAnswerException e) {
            return msg.t("input.invalid_number");
        }
    }

    // Karta o'rniga: qaysi ovqatga nima qo'shildi va kun kaloriyasi qanchadan qanchaga o'zgardi
    private String savedText(AppUser u, Meal meal) {
        return changes.saved(
                meal,
                summaryService.day(u, meal.getLocalDate()),
                summaryService.today(u),
                ZoneId.of(u.getTimezone()));
    }

    // Karta o'rniga: qaysi ovqat bekor qilindi va u kunga qo'shilmadi
    private String cancelledText(AppUser u, Meal meal) {
        return changes.cancelled(
                meal,
                summaryService.day(u, meal.getLocalDate()),
                summaryService.today(u),
                ZoneId.of(u.getTimezone()));
    }

    // Eskirgan: meal yo'q yoki mealAi.activeQuestion bo'sh
    private Active active(AppUser u, long mealId, int qIdx) {
        Meal meal = mealService.get(u, mealId);
        return mealAi.activeQuestion(meal, qIdx)
                .map(q -> new Active(meal, q))
                .orElse(null);
    }

    private void show(long chatId, long messageId, Meal meal) {
        RenderedCard card = cardRenderer.render(meal);
        api.editMessageText(
                chatId,
                messageId,
                card.text(),
                card.keyboard());
    }

    // Tugmalarsiz matn
    private void close(long chatId, long messageId, String text) {
        api.editMessageText(
                chatId,
                messageId,
                text,
                null);
    }

    private String guarded(Supplier<String> action) {
        try {
            return action.get();
        } catch (MealNotFoundException | MealNotActiveException e) {
            return msg.t("meal.stale");
        }
    }
}
