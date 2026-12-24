package org.platform.life_log.service.telegram.handler.callback;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.Role;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.exception.IllegalRoleChangeException;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.payload.telegram.MessageRef;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.mapper.PersonCardRenderer;
import org.platform.life_log.service.telegram.session.PeopleFlow;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:50
 */
@Component
@RequiredArgsConstructor
public class PeopleCallbackHandler implements CallbackHandler {

    private final UserService userService;
    private final UserStateService stateService;
    private final PeopleFlow people;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public String prefix() {
        return PersonCardRenderer.PREFIX;
    }

    @Override
    public String handle(BotContext ctx, CallbackData data) {
        if (!ctx.isAdmin()) {
            return msg.t("admin.forbidden");
        }
        MessageRef at = MessageRef.of(ctx);
        try {
            return switch (data.arg(0)) {
                case PersonCardRenderer.LIST -> {
                    people.list(ctx.user(), ctx.chatId(), at, data.intArg(1), false);
                    yield null;
                }
                case PersonCardRenderer.PAGE -> {
                    people.list(ctx.user(), ctx.chatId(), at, data.intArg(1), true);
                    yield null;
                }
                case PersonCardRenderer.VIEW -> {
                    people.person(ctx.user(), ctx.chatId(), at, data.longArg(1));
                    yield null;
                }
                case PersonCardRenderer.ROLE -> role(
                        ctx,
                        at,
                        data.longArg(1),
                        data.arg(2));
                case PersonCardRenderer.LIMIT -> {
                    askLimit(ctx, at, data.longArg(1));
                    yield null;
                }
                case PersonCardRenderer.NOOP -> null;
                default -> null;
            };
        } catch (IllegalArgumentException e) {
            // Eskirgan yoki soxta callback (noma'lum odam, rol yoki sahifa)
            return msg.t("meal.stale");
        }
    }

    private String role(
            BotContext ctx,
            MessageRef at,
            long userId,
            String code) {
        Role role = switch (code) {
            case "U" -> Role.USER;
            case "A" -> Role.ADMIN;
            case "B" -> Role.BLOCKED;
            default -> throw new IllegalArgumentException("Unknown role code");
        };
        try {
            userService.changeRole(userId, role, ctx.user());
        } catch (IllegalRoleChangeException e) {
            return switch (e.getReason()) {
                case IllegalRoleChangeException.ENV_ADMIN -> msg.t("admin.env_admin_locked");
                case IllegalRoleChangeException.SELF -> msg.t("admin.self_locked");
                case IllegalRoleChangeException.LAST_ADMIN -> msg.t("admin.last_admin");
                default -> msg.t("meal.stale");
            };
        }
        people.person(ctx.user(), ctx.chatId(), at, userId);
        return null;
    }

    private void askLimit(
            BotContext ctx,
            MessageRef at,
            long userId) {
        stateService.set(
                ctx.user(),
                UserState.ADMIN_USER_LIMIT,
                Map.of(
                        "userId",
                        userId,
                        "msgId",
                        at.messageId(),
                        "photo",
                        at.photo()));
        api.sendMessage(ctx.chatId(), msg.t("admin.limit_prompt"), null);
    }
}
