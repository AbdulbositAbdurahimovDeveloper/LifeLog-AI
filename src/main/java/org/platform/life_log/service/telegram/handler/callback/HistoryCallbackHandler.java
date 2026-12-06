package org.platform.life_log.service.telegram.handler.callback;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.exception.MealNotActiveException;
import org.platform.life_log.exception.MealNotFoundException;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.AttachmentService;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.service.telegram.mapper.HistoryKeyboard;
import org.platform.life_log.service.telegram.mapper.MealCardRenderer;
import org.platform.life_log.service.telegram.mapper.ReportFormatter;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 11:00
 */
@Component
@RequiredArgsConstructor
public class HistoryCallbackHandler implements CallbackHandler {

    private static final String PREFIX = "h";
    private static final String DAY = "d";
    private static final String VIEW = "v";
    private static final String DELETE = "x";

    private final DailySummaryService summaryService;
    private final MealService mealService;
    private final AttachmentService attachmentService;
    private final ReportFormatter formatter;
    private final MealCardRenderer cardRenderer;
    private final Keyboards keyboards;
    private final HistoryKeyboard historyKeyboard;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public String prefix() {
        return PREFIX;
    }

    @Override
    public String handle(BotContext ctx, CallbackData data) {
        return switch (data.arg(0)) {
            case DAY -> showDay(ctx, data.longArg(1));
            case VIEW -> showMeal(ctx, data.longArg(1));
            case DELETE -> deleteMeal(ctx, data.longArg(1));
            default -> null;
        };
    }

    private String showDay(BotContext ctx, long epochDay) {
        AppUser u = ctx.user();
        LocalDate today = summaryService.today(u);
        LocalDate date = LocalDate.ofEpochDay(epochDay);
        DaySummary day = summaryService.day(u, date);
        api.editMessageText(
                ctx.chatId(),
                ctx.callback().getMessage().getMessageId(),
                formatter.day(day, date.equals(today)),
                historyKeyboard.of(u, day, today));
        return null;
    }

    private String showMeal(BotContext ctx, long mealId) {
        Meal meal;
        try {
            meal = mealService.get(ctx.user(), mealId);
        } catch (MealNotFoundException e) {
            return msg.t("meal.stale");
        }
        if (meal.getStatus() != MealStatus.SAVED) {
            return msg.t("meal.stale");
        }
        String details = cardRenderer.details(meal);
        InlineKeyboardMarkup keyboard = keyboards.mealDelete(mealId);
        attachmentService.firstForMeal(mealId).ifPresentOrElse(
                attachment -> api.sendPhoto(
                        ctx.chatId(),
                        attachment.getTelegramFileId(),
                        details,
                        keyboard),
                () -> api.sendMessage(ctx.chatId(), details, keyboard));
        return null;
    }

    private String deleteMeal(BotContext ctx, long mealId) {
        try {
            mealService.softDelete(ctx.user(), mealId);
        } catch (MealNotFoundException | MealNotActiveException e) {
            return msg.t("meal.stale");
        }
        api.sendMessage(ctx.chatId(), msg.t("history.deleted"), null);
        return null;
    }
}
