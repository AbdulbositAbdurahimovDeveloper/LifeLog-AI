package org.platform.life_log.service.telegram.handler.callback;

import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.exception.MealNotActiveException;
import org.platform.life_log.exception.MealNotFoundException;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.payload.telegram.MessageRef;
import org.platform.life_log.service.contract.AttachmentService;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.service.telegram.mapper.MealCardRenderer;
import org.platform.life_log.service.telegram.mapper.MealChangeFormatter;
import org.platform.life_log.service.telegram.session.HistoryFlow;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.HtmlText;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 11:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HistoryCallbackHandler implements CallbackHandler {

    private static final String PREFIX = "h";
    private static final String DAY = "d";
    private static final String VIEW = "v";
    private static final String DELETE = "x";

    private final MealService mealService;
    private final AttachmentService attachmentService;
    private final MealCardRenderer cardRenderer;
    private final MealChangeFormatter changes;
    private final DailySummaryService summaryService;
    private final HistoryFlow flow;
    private final Keyboards keyboards;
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
            case DELETE -> deleteMeal(ctx, data);
            default -> null;
        };
    }

    private String showDay(BotContext ctx, long epochDay) {
        flow.show(
                ctx.user(),
                ctx.chatId(),
                ctx.callback().getMessage().getMessageId(),
                LocalDate.ofEpochDay(epochDay));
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
        InlineKeyboardMarkup keyboard = keyboards.mealDelete(mealId, ctx.callback().getMessage().getMessageId());
        attachmentService.firstForMeal(mealId).ifPresentOrElse(
                attachment -> api.sendPhoto(
                        ctx.chatId(),
                        attachment.getTelegramFileId(),
                        details,
                        keyboard),
                () -> api.sendMessage(ctx.chatId(), details, keyboard));
        return null;
    }

    // Ovqat kartasi xulosaga aylanadi: nima, qachon o'chirildi va kun kaloriyasi qanchadan qanchaga tushdi.
    // Ovqat ochilgan kun ro'yxati ham yangilanadi (eski tugmada uning id'si yo'q: unda tegilmaydi).
    private String deleteMeal(BotContext ctx, CallbackData data) {
        long mealId = data.longArg(1);
        AppUser u = ctx.user();
        Meal meal;
        try {
            meal = mealService.softDelete(u, mealId);
        } catch (MealNotFoundException | MealNotActiveException e) {
            return msg.t("meal.stale");
        }
        String text = changes.deleted(
                meal,
                summaryService.day(u, meal.getLocalDate()),
                summaryService.today(u),
                ZoneId.of(u.getTimezone()));
        MessageRef at = MessageRef.of(ctx);
        try {
            if (at.photo()) {
                api.editCaption(ctx.chatId(), at.messageId(), text, null);
            } else {
                api.editHtml(ctx.chatId(), at.messageId(), text, null);
            }
        } catch (RuntimeException e) {
            log.warn("Deleted meal card update failed. mealId={}, error={}", mealId, e.getClass().getSimpleName());
            api.sendMessage(ctx.chatId(), HtmlText.plain(text), null);
        }
        if (data.args().size() > 2) {
            try {
                flow.show(u, ctx.chatId(), data.longArg(2), meal.getLocalDate());
            } catch (RuntimeException e) {
                log.warn("Day list refresh failed. mealId={}, error={}", mealId, e.getClass().getSimpleName());
            }
        }
        return null;
    }
}
