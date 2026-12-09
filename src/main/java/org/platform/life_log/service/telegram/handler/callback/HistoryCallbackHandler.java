package org.platform.life_log.service.telegram.handler.callback;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.Attachment;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.exception.MealNotFoundException;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.AttachmentService;
import org.platform.life_log.service.contract.MealService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.service.telegram.mapper.MealCardRenderer;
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

    private final MealService mealService;
    private final AttachmentService attachmentService;
    private final MealCardRenderer cardRenderer;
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
        InlineKeyboardMarkup keyboard = keyboards.closeMessage();
        attachmentService.firstForMeal(mealId).ifPresentOrElse(
                attachment -> sendPhoto(ctx.chatId(), attachment, details, keyboard),
                () -> api.sendMessage(ctx.chatId(), details, keyboard));
        return null;
    }

    // Faqat xabar o'chadi, ovqat va kun hisobi o'zgarmaydi
    private String closeMessage(BotContext ctx) {
        long messageId = ctx.callback().getMessage().getMessageId();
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
