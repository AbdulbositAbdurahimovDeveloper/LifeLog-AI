package org.platform.life_log.service.telegram.handler.callback;

import java.time.ZoneId;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.exception.IllegalRoleChangeException;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.mapper.PersonCardRenderer;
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
    private final PersonCardRenderer renderer;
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
        long messageId = ctx.callback().getMessage().getMessageId();
        try {
            return switch (data.arg(0)) {
                case PersonCardRenderer.LIST -> {
                    showList(ctx, messageId, data.intArg(1));
                    yield null;
                }
                case PersonCardRenderer.VIEW -> {
                    showCard(ctx, messageId, data.longArg(1));
                    yield null;
                }
                case PersonCardRenderer.ROLE -> role(
                        ctx,
                        messageId,
                        data.longArg(1),
                        data.arg(2));
                case PersonCardRenderer.LIMIT -> {
                    askLimit(ctx, messageId, data.longArg(1));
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

    private void showList(
            BotContext ctx,
            long messageId,
            int page) {
        RenderedCard card = renderer.list(userService.list(page, PersonCardRenderer.PAGE_SIZE), zone(ctx.user()));
        api.editMessageText(
                ctx.chatId(),
                messageId,
                card.text(),
                card.keyboard());
    }

    private void showCard(
            BotContext ctx,
            long messageId,
            long userId) {
        RenderedCard card = renderer.card(userService.get(userId), zone(ctx.user()));
        api.editMessageText(
                ctx.chatId(),
                messageId,
                card.text(),
                card.keyboard());
    }

    private String role(
            BotContext ctx,
            long messageId,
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
                case IllegalRoleChangeException.LAST_ADMIN -> msg.t("admin.last_admin");
                default -> msg.t("meal.stale");
            };
        }
        showCard(ctx, messageId, userId);
        return null;
    }

    private void askLimit(
            BotContext ctx,
            long messageId,
            long userId) {
        stateService.set(
                ctx.user(),
                UserState.ADMIN_USER_LIMIT,
                Map.of(
                        "userId",
                        userId,
                        "msgId",
                        messageId));
        api.sendMessage(ctx.chatId(), msg.t("admin.limit_prompt"), null);
    }

    private ZoneId zone(AppUser admin) {
        return ZoneId.of(admin.getTimezone());
    }
}
