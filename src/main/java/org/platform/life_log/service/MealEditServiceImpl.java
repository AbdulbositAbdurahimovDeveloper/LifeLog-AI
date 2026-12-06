package org.platform.life_log.service;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.enums.AiPurpose;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.enums.MealType;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.exception.AiNotConfiguredException;
import org.platform.life_log.exception.AiUnavailableException;
import org.platform.life_log.exception.DailyLimitExceededException;
import org.platform.life_log.exception.MealNotActiveException;
import org.platform.life_log.exception.MealNotFoundException;
import org.platform.life_log.payload.ai.food.AnalysisOutcome;
import org.platform.life_log.payload.ai.food.AnalysisRequest;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.ai.food.FoodAnalyzer;
import org.platform.life_log.service.contract.MealEditService;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.mapper.MealCardRenderer;
import org.platform.life_log.service.telegram.mapper.MealEditRenderer;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.NumberInput;
import org.springframework.stereotype.Service;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 16:10
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MealEditServiceImpl implements MealEditService {

    private static final Set<MealStatus> ACTIVE = EnumSet.of(MealStatus.DRAFT, MealStatus.SAVED);
    private static final double MIN_GRAMS = 1;
    private static final double MAX_GRAMS = 5000;
    private static final int MAX_NAME_LENGTH = 100;
    private static final String MEAL_ID = "mealId";
    private static final String POS = "pos";
    private static final String MSG_ID = "msgId";

    private final MealService mealService;
    private final FoodAnalyzer foodAnalyzer;
    private final MealCardRenderer cardRenderer;
    private final MealEditRenderer editRenderer;
    private final UserStateService userStateService;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public String menu(
            AppUser u,
            long chatId,
            long messageId,
            long mealId) {
        return guarded(() -> {
            Meal meal = active(u, mealId);
            if (meal == null) {
                return msg.t("meal.stale");
            }
            show(chatId, messageId, editRenderer.menu(meal));
            return null;
        });
    }

    @Override
    public String card(
            AppUser u,
            long chatId,
            long messageId,
            long mealId) {
        return guarded(() -> {
            Meal meal = active(u, mealId);
            if (meal == null) {
                return msg.t("meal.stale");
            }
            show(chatId, messageId, cardRenderer.render(meal));
            return null;
        });
    }

    @Override
    public String item(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int pos) {
        return guarded(() -> {
            Meal meal = active(u, mealId);
            MealItem item = itemAt(meal, pos);
            if (item == null) {
                return msg.t("meal.stale");
            }
            show(chatId, messageId, editRenderer.item(meal, item));
            return null;
        });
    }

    @Override
    public String gramsPrompt(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int pos) {
        return prompt(
                u,
                chatId,
                messageId,
                mealId,
                pos,
                UserState.MEAL_EDIT_GRAMS,
                "meal.edit.grams_prompt");
    }

    @Override
    public String namePrompt(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int pos) {
        return prompt(
                u,
                chatId,
                messageId,
                mealId,
                pos,
                UserState.MEAL_EDIT_NAME,
                "meal.edit.name_prompt");
    }

    @Override
    public String remove(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int pos) {
        return guarded(() -> {
            Meal meal = active(u, mealId);
            if (itemAt(meal, pos) == null) {
                return msg.t("meal.stale");
            }
            if (meal.getItems().size() == 1) {
                return msg.t("meal.edit.last_item");
            }
            show(chatId, messageId, editRenderer.menu(mealService.removeItem(u, mealId, pos)));
            return null;
        });
    }

    @Override
    public String addPrompt(
            AppUser u,
            long chatId,
            long messageId,
            long mealId) {
        return guarded(() -> {
            if (active(u, mealId) == null) {
                return msg.t("meal.stale");
            }
            userStateService.set(u, UserState.MEAL_ADD_ITEM, Map.of(MEAL_ID, mealId, MSG_ID, messageId));
            api.sendMessage(chatId, msg.t("meal.edit.add_prompt"), null);
            return null;
        });
    }

    @Override
    public String types(
            AppUser u,
            long chatId,
            long messageId,
            long mealId) {
        return guarded(() -> {
            Meal meal = active(u, mealId);
            if (meal == null) {
                return msg.t("meal.stale");
            }
            show(chatId, messageId, editRenderer.types(meal));
            return null;
        });
    }

    @Override
    public String setType(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            String type) {
        return guarded(() -> {
            MealType mealType = mealType(type);
            if (mealType == null || active(u, mealId) == null) {
                return msg.t("meal.stale");
            }
            show(chatId, messageId, cardRenderer.render(mealService.changeType(u, mealId, mealType)));
            return null;
        });
    }

    @Override
    public String typed(AppUser u, long chatId, String text) {
        return guarded(() -> {
            Map<String, Object> payload = userStateService.payload(u);
            if (!(payload.get(MEAL_ID) instanceof Number mealId) || !(payload.get(MSG_ID) instanceof Number msgId)) {
                userStateService.clear(u);
                return msg.t("meal.stale");
            }
            Meal meal = active(u, mealId.longValue());
            int pos = payload.get(POS) instanceof Number number ? number.intValue() : 0;
            boolean needsItem = u.getState() != UserState.MEAL_ADD_ITEM;
            if (meal == null || (needsItem && itemAt(meal, pos) == null)) {
                userStateService.clear(u);
                return msg.t("meal.stale");
            }
            return switch (u.getState()) {
                case MEAL_EDIT_GRAMS -> typedGrams(
                        u,
                        chatId,
                        msgId.longValue(),
                        mealId.longValue(),
                        pos,
                        text);
                case MEAL_EDIT_NAME -> typedName(
                        u,
                        chatId,
                        msgId.longValue(),
                        mealId.longValue(),
                        pos,
                        text);
                case MEAL_ADD_ITEM -> typedAdd(
                        u,
                        chatId,
                        msgId.longValue(),
                        mealId.longValue(),
                        text);
                default -> null;
            };
        });
    }

    private String typedGrams(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int pos,
            String text) {
        OptionalDouble value = NumberInput.parse(text);
        // Noto'g'ri raqamda holat saqlanadi: foydalanuvchi qayta yozadi
        if (value.isEmpty() || value.getAsDouble() < MIN_GRAMS || value.getAsDouble() > MAX_GRAMS) {
            return msg.t("input.invalid_number");
        }
        userStateService.clear(u);
        Meal meal = mealService.applyGrams(
                u,
                mealId,
                pos,
                BigDecimal.valueOf(value.getAsDouble()),
                true);
        show(chatId, messageId, cardRenderer.render(meal));
        return null;
    }

    private String typedName(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int pos,
            String text) {
        String name = text == null ? "" : text.trim();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            return msg.t("meal.edit.name_invalid");
        }
        userStateService.clear(u);
        return analyzeThen(
                u,
                chatId,
                messageId,
                mealId,
                name + ", 100 g",
                AiPurpose.RENAME,
                outcome -> mealService.renameItem(u, mealId, pos, outcome));
    }

    private String typedAdd(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            String text) {
        userStateService.clear(u);
        return analyzeThen(
                u,
                chatId,
                messageId,
                mealId,
                text,
                AiPurpose.ANALYZE,
                outcome -> mealService.addItems(u, mealId, outcome));
    }

    // AI chaqiruvi tranzaksiyadan tashqarida
    private String analyzeThen(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            String text,
            AiPurpose purpose,
            Function<AnalysisOutcome, Meal> apply) {
        show(chatId, messageId, new RenderedCard(msg.t("meal.analyzing"), null));
        try {
            AnalysisOutcome outcome = foodAnalyzer.analyze(new AnalysisRequest(
                    u,
                    List.of(),
                    text,
                    null,
                    purpose,
                    mealId));
            if (!outcome.result().isFood() || outcome.result().items().isEmpty()) {
                restore(u, chatId, messageId, mealId);
                return msg.t("meal.not_food");
            }
            show(chatId, messageId, cardRenderer.render(apply.apply(outcome)));
            return null;
        } catch (MealNotActiveException | MealNotFoundException e) {
            restore(u, chatId, messageId, mealId);
            return msg.t("meal.stale");
        } catch (RuntimeException e) {
            restore(u, chatId, messageId, mealId);
            return failure(mealId, e);
        }
    }

    // "Tahlil qilinmoqda" xabari hech qachon qolib ketmasin: karta yoki yakuniy holat matni
    private void restore(
            AppUser u,
            long chatId,
            long messageId,
            long mealId) {
        try {
            Meal meal = active(u, mealId);
            show(chatId, messageId, meal == null
                    ? new RenderedCard(msg.t("meal.stale"), null)
                    : cardRenderer.render(meal));
        } catch (MealNotFoundException e) {
            show(chatId, messageId, new RenderedCard(msg.t("meal.stale"), null));
        }
    }

    private String failure(long mealId, RuntimeException e) {
        if (e instanceof DailyLimitExceededException) {
            return msg.t("ai.limit_reached");
        }
        if (e instanceof AiNotConfiguredException) {
            return msg.t("ai.not_configured");
        }
        if (e instanceof AiUnavailableException) {
            return msg.t("ai.unavailable");
        }
        log.error("Meal edit failed. mealId={}, error={}", mealId, e.getClass().getSimpleName());
        return msg.t("meal.error");
    }

    private String prompt(
            AppUser u,
            long chatId,
            long messageId,
            long mealId,
            int pos,
            UserState state,
            String promptKey) {
        return guarded(() -> {
            if (itemAt(active(u, mealId), pos) == null) {
                return msg.t("meal.stale");
            }
            userStateService.set(u, state, Map.of(MEAL_ID, mealId, POS, pos, MSG_ID, messageId));
            api.sendMessage(chatId, msg.t(promptKey), null);
            return null;
        });
    }

    // Eskirgan (CANCELLED / DELETED) bo'lsa null
    private Meal active(AppUser u, long mealId) {
        Meal meal = mealService.get(u, mealId);
        return ACTIVE.contains(meal.getStatus()) ? meal : null;
    }

    private MealItem itemAt(Meal meal, int pos) {
        return meal == null ? null : meal.getItems().stream()
                .filter(item -> item.getPosition() == pos)
                .findFirst()
                .orElse(null);
    }

    private MealType mealType(String name) {
        try {
            return MealType.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private void show(long chatId, long messageId, RenderedCard card) {
        api.editMessageText(
                chatId,
                messageId,
                card.text(),
                card.keyboard());
    }

    private String guarded(Supplier<String> action) {
        try {
            return action.get();
        } catch (MealNotFoundException | MealNotActiveException e) {
            return msg.t("meal.stale");
        }
    }
}
