package org.platform.life_log.service.telegram.handler.callback;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.MealAnswerService;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 14:30
 */
@Component
@RequiredArgsConstructor
public class MealCallbackHandler implements CallbackHandler {

    private static final String PREFIX = "m";
    private static final String OPTION = "q";
    private static final String OTHER = "o";
    private static final String DONT_KNOW = "x";
    private static final String CONFIRM = "y";
    private static final String CONFIRM_SUMMARY = "s";
    private static final String CANCEL = "n";

    private final MealAnswerService answerService;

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
            case OPTION -> answerService.option(
                    u,
                    chatId,
                    messageId,
                    mealId,
                    data.intArg(2),
                    data.intArg(3));
            case OTHER -> answerService.prompt(
                    u,
                    chatId,
                    mealId,
                    data.intArg(2));
            case DONT_KNOW -> answerService.skip(
                    u,
                    chatId,
                    messageId,
                    mealId,
                    data.intArg(2));
            case CONFIRM -> answerService.confirm(
                    u,
                    chatId,
                    messageId,
                    mealId);
            case CONFIRM_SUMMARY -> answerService.confirmFromSummary(
                    u,
                    chatId,
                    mealId);
            case CANCEL -> answerService.cancel(
                    u,
                    chatId,
                    messageId,
                    mealId);
            default -> null;
        };
    }
}
