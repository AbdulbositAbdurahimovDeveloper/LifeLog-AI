package org.platform.life_log.service.telegram.handler.callback;

import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Attachment;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.MealStatus;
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
import org.platform.life_log.service.telegram.mapper.PhotoPlaceholderRenderer;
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
    // Eski tugmalarda ham shu kod (h:x:mealId:listId): ular ham faqat xabarni o'chiradi
    private static final String CLOSE = "x";
    // Ovqatni tarixdan o'chirish: so'rash, tasdiqlash, qaytish (mealId:listId)
    private static final String ASK_DELETE = "a";
    private static final String DELETE = "r";
    private static final String KEEP = "k";

    private final MealService mealService;
    private final AttachmentService attachmentService;
    private final MealCardRenderer cardRenderer;
    private final MealChangeFormatter changes;
    private final DailySummaryService summaryService;
    private final PhotoPlaceholderRenderer placeholderRenderer;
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
            case CLOSE -> closeMessage(ctx);
            case ASK_DELETE -> askDelete(ctx, data.longArg(1), data.longArg(2));
            case DELETE -> deleteMeal(ctx, data.longArg(1), data.longArg(2));
            case KEEP -> keepMeal(ctx, data.longArg(1), data.longArg(2));
            default -> null;
        };
    }

    private String showDay(BotContext ctx, long epochDay) {
        flow.show(
                ctx.user(),
                ctx.chatId(),
                messageId(ctx),
                LocalDate.ofEpochDay(epochDay));
        return null;
    }

    private String showMeal(BotContext ctx, long mealId) {
        Meal meal = savedMeal(ctx, mealId);
        if (meal == null) {
            return msg.t("meal.stale");
        }
        String details = cardRenderer.details(meal);
        InlineKeyboardMarkup keyboard = keyboards.historyMeal(mealId, messageId(ctx));
        attachmentService.firstForMeal(mealId).ifPresentOrElse(
                attachment -> sendPhoto(ctx.chatId(), attachment, details, keyboard),
                () -> api.sendMessage(ctx.chatId(), details, keyboard));
        return null;
    }

    // Rasm va matn joyida qoladi, faqat tugmalar almashadi; savol toast bo'lib chiqadi
    private String askDelete(BotContext ctx, long mealId, long listId) {
        if (savedMeal(ctx, mealId) == null) {
            return msg.t("meal.stale");
        }
        api.editMessageReplyMarkup(ctx.chatId(), messageId(ctx), keyboards.historyMealDelete(mealId, listId));
        return msg.t("history.delete_ask");
    }

    private String keepMeal(BotContext ctx, long mealId, long listId) {
        api.editMessageReplyMarkup(ctx.chatId(), messageId(ctx), keyboards.historyMeal(mealId, listId));
        return null;
    }

    private String deleteMeal(BotContext ctx, long mealId, long listId) {
        if (savedMeal(ctx, mealId) == null) {
            return msg.t("meal.stale");
        }
        AppUser user = ctx.user();
        Meal meal = mealService.delete(user, mealId);
        String text = changes.deleted(
                meal,
                summaryService.day(user, meal.getLocalDate()),
                summaryService.today(user),
                ZoneId.of(user.getTimezone()));
        MessageRef at = MessageRef.of(ctx);
        if (at.photo()) {
            api.editCaption(ctx.chatId(), at.messageId(), text, keyboards.closeMessage());
        } else {
            api.editHtml(ctx.chatId(), at.messageId(), text, keyboards.closeMessage());
        }
        flow.show(user, ctx.chatId(), listId, meal.getLocalDate());
        return null;
    }

    // Topilmasa yoki allaqachon o'chirilgan bo'lsa null
    private Meal savedMeal(BotContext ctx, long mealId) {
        try {
            Meal meal = mealService.get(ctx.user(), mealId);
            return meal.getStatus() == MealStatus.SAVED ? meal : null;
        } catch (MealNotFoundException e) {
            return null;
        }
    }

    private long messageId(BotContext ctx) {
        return ctx.callback().getMessage().getMessageId();
    }

    // Faqat xabar o'chadi, ovqat va kun hisobi o'zgarmaydi
    private String closeMessage(BotContext ctx) {
        long messageId = messageId(ctx);
        try {
            api.deleteMessage(ctx.chatId(), messageId);
        } catch (RuntimeException e) {
            // Telegram 48 soatdan eski xabarni o'chirmaydi: unda faqat tugma olib tashlanadi
            log.warn("Meal message delete failed. error={}", e.getClass().getSimpleName());
            api.editMessageReplyMarkup(ctx.chatId(), messageId, null);
        }
        return null;
    }

    // Tartib: Telegram file_id, keyin R2'dagi nusxa, u ham bo'lmasa statik "rasm yo'q" kartasi.
    // file_id faqat rasmni qabul qilgan bot uchun ishlaydi: bot almashganda eski rasmlar shu yerda yiqiladi
    private void sendPhoto(long chatId, Attachment attachment, String details, InlineKeyboardMarkup keyboard) {
        try {
            api.sendPhoto(chatId, attachment.getTelegramFileId(), details, keyboard);
            return;
        } catch (RuntimeException e) {
            log.warn(
                    "Meal photo by file id failed. attachmentId={}, error={}",
                    attachment.getId(),
                    e.getClass().getSimpleName());
        }
        // sendImage izohni HTML deb o'qiydi, sendPhoto esa oddiy matn deb: nomlardagi < va & escape qilinadi
        String caption = HtmlText.escape(details);
        try {
            api.sendImage(chatId, attachmentService.bytesOf(attachment), caption, keyboard);
            return;
        } catch (RuntimeException e) {
            log.warn(
                    "Meal photo from storage failed. attachmentId={}, error={}",
                    attachment.getId(),
                    e.getClass().getSimpleName());
        }
        api.sendImage(chatId, placeholderRenderer.render(), caption, keyboard);
    }
}
