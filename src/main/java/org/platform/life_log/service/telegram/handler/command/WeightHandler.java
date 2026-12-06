package org.platform.life_log.service.telegram.handler.command;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.session.WeightFlow;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:30
 */
@Component
@RequiredArgsConstructor
public class WeightHandler implements MessageHandler {

    private static final String COMMAND = "vazn";

    private final WeightFlow flow;
    private final Msg msg;

    @Override
    public boolean supports(BotContext ctx) {
        return ctx.isCommand(COMMAND) || msg.t("menu.weight").equals(ctx.text());
    }

    @Override
    public void handle(BotContext ctx) {
        String arg = argument(ctx.text());
        if (arg.isEmpty()) {
            flow.prompt(ctx);
        } else {
            flow.submit(ctx, arg);
        }
    }

    // "/vazn 72,5" -> "72,5"; "/vazn@Bot" va menyu matni -> ""
    private String argument(String text) {
        int space = text.indexOf(' ');
        return text.startsWith("/") && space > 0 ? text.substring(space + 1).trim() : "";
    }
}
