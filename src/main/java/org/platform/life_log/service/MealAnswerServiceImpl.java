package org.platform.life_log.service;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.AiPurpose;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.enums.QuestionType;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.exception.MealNotActiveException;
import org.platform.life_log.exception.MealNotFoundException;
import org.platform.life_log.payload.ai.food.AiQuestion;
import org.platform.life_log.payload.ai.food.AnalysisContext;
import org.platform.life_log.payload.ai.food.AnalysisOutcome;
import org.platform.life_log.payload.ai.food.AnalysisRequest;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.ai.food.FoodAnalyzer;
import org.platform.life_log.service.contract.AttachmentService;
import org.platform.life_log.service.contract.DailySummaryService;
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

    private static final Set<MealStatus> ACTIVE = EnumSet.of(MealStatus.DRAFT, MealStatus.SAVED);
    private static final double MIN_GRAMS = 1;
    private static final double MAX_GRAMS = 5000;

    private final MealService mealService;
    private final AttachmentService attachmentService;
    private final FoodAnalyzer foodAnalyzer;
    private final MealCardRenderer cardRenderer;
    private final MealCardRecovery recovery;
    private final MealChangeFormatter changes;
    private final DailySummaryService summaryService;
    private final UserStateService userStateService;
    private final TelegramApi api;
    private final AppProp appProp;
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
            if (active.question().type() == QuestionType.GRAMS && grams(text) == null) {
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
        long mealId = active.meal().getId();
        if (active.question().type() == QuestionType.GRAMS) {
            BigDecimal grams = grams(text);
            if (grams == null) {
                return msg.t("input.invalid_number");
            }
            int position = active.question().itemIndex() + 1;
            mealService.applyGrams(
                    u,
                    mealId,
                    position,
                    grams,
                    false);
            show(chatId, messageId, mealService.advanceQuestion(u, mealId));
            return null;
        }
        return clarify(
                u,
                chatId,
                messageId,
                active,
                text);
    }

    // AI chaqiruvi tranzaksiyadan tashqarida
    private String clarify(
            AppUser u,
            long chatId,
            long messageId,
            Active active,
            String answer) {
        Meal meal = active.meal();
        long mealId = meal.getId();
        if (meal.getClarificationRound() >= appProp.getMeal().getMaxClarificationRounds()) {
            show(chatId, messageId, mealService.advanceQuestion(u, mealId));
            return null;
        }
        close(chatId, messageId, msg.t("meal.analyzing"));
        try {
            AnalysisOutcome outcome = foodAnalyzer.analyze(new AnalysisRequest(
                    u,
                    attachmentService.imagesForMeal(mealId),
                    meal.getNote(),
                    new AnalysisContext(meal.getAiRawResponse(), active.question().text() + ": " + answer),
                    AiPurpose.CLARIFY,
                    mealId));
            boolean usable = outcome.result().isFood() && !outcome.result().items().isEmpty();
            show(chatId, messageId, usable
                    ? mealService.replaceItems(u, mealId, outcome)
                    : mealService.advanceQuestion(u, mealId));
            return null;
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

    // Eskirgan: meal yo'q, faol emas, savol indeksi mos emas yoki savolning ovqati topilmaydi
    private Active active(AppUser u, long mealId, int qIdx) {
        Meal meal = mealService.get(u, mealId);
        int encoded = meal.getClarificationRound() * 100 + meal.getQuestionIndex();
        if (!ACTIVE.contains(meal.getStatus()) || encoded != qIdx) {
            return null;
        }
        return cardRenderer.currentQuestion(meal)
                .filter(q -> meal.getItems().stream().anyMatch(item -> item.getPosition() == q.itemIndex() + 1))
                .map(q -> new Active(meal, q))
                .orElse(null);
    }

    private BigDecimal grams(String text) {
        OptionalDouble value = NumberInput.parse(text);
        return value.isPresent() && value.getAsDouble() >= MIN_GRAMS && value.getAsDouble() <= MAX_GRAMS
                ? BigDecimal.valueOf(value.getAsDouble())
                : null;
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
