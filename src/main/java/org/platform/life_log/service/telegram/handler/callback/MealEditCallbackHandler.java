package org.platform.life_log.service.telegram.handler.callback;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.MealEditService;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 16:10
 */
@Component
@RequiredArgsConstructor
public class MealEditCallbackHandler implements CallbackHandler {

    private static final String PREFIX = "e";
    private static final String MENU = "m";
    private static final String BACK = "b";
    private static final String ITEM = "i";
    private static final String GRAMS = "g";
    private static final String RENAME = "r";
    private static final String DELETE = "d";
    private static final String ADD = "a";
    private static final String TYPES = "t";
    private static final String SET_TYPE = "s";

    private final MealEditService editService;

    @Override
    public String prefix() {
        return PREFIX;
    }

    @Override
    public String handle(BotContext ctx, CallbackData data) {
        AppUser u = ctx.user();
        long chatId = ctx.chatId();
        long messageId = ctx.callback().getMessage().getMessageId();
        long mealId = data.longArg(1);
        return switch (data.arg(0)) {
            case MENU -> editService.menu(
                    u,
                    chatId,
                    messageId,
                    mealId);
            case BACK -> editService.card(
                    u,
                    chatId,
                    messageId,
                    mealId);
            case ITEM -> editService.item(
                    u,
                    chatId,
                    messageId,
                    mealId,
                    data.intArg(2));
            case GRAMS -> editService.gramsPrompt(
                    u,
                    chatId,
                    messageId,
                    mealId,
                    data.intArg(2));
            case RENAME -> editService.namePrompt(
                    u,
                    chatId,
                    messageId,
                    mealId,
                    data.intArg(2));
            case DELETE -> editService.remove(
                    u,
                    chatId,
                    messageId,
                    mealId,
                    data.intArg(2));
            case ADD -> editService.addPrompt(
                    u,
                    chatId,
                    messageId,
                    mealId);
            case TYPES -> editService.types(
                    u,
                    chatId,
                    messageId,
                    mealId);
            case SET_TYPE -> editService.setType(
                    u,
                    chatId,
                    messageId,
                    mealId,
                    data.args().size() > 2 ? data.arg(2) : null);
            default -> null;
        };
    }
}
