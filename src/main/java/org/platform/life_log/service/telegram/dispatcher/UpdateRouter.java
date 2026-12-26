package org.platform.life_log.service.telegram.dispatcher;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.records.UpsertResult;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.AccessGate;
import org.platform.life_log.service.telegram.handler.contract.CallbackHandler;
import org.platform.life_log.service.telegram.handler.contract.MessageHandler;
import org.platform.life_log.service.telegram.handler.contract.StateHandler;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.ErrorLocation;
import org.platform.life_log.utils.Msg;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
@Slf4j
@Component
public class UpdateRouter implements UpdateSink {

    private final UserService userService;
    private final UserStateService stateService;
    private final TelegramApi api;
    private final Keyboards keyboards;
    private final Msg msg;
    private final ObjectProvider<AccessGate> accessGate;
    private final List<MessageHandler> messageHandlers;
    private final Map<String, CallbackHandler> callbackHandlers;
    private final Map<UserState, StateHandler> stateHandlers = new EnumMap<>(UserState.class);

    public UpdateRouter(
            UserService userService,
            UserStateService stateService,
            TelegramApi api,
            Keyboards keyboards,
            Msg msg,
            ObjectProvider<AccessGate> accessGate,
            List<MessageHandler> messageHandlers,
            List<CallbackHandler> callbackHandlers,
            List<StateHandler> stateHandlers) {
        this.userService = userService;
        this.stateService = stateService;
        this.api = api;
        this.keyboards = keyboards;
        this.msg = msg;
        this.accessGate = accessGate;
        this.messageHandlers = messageHandlers.stream().sorted(Comparator.comparingInt(MessageHandler::order)).toList();
        this.callbackHandlers = callbackHandlers.stream().collect(Collectors.toMap(CallbackHandler::prefix, Function.identity()));
        stateHandlers.forEach(h -> h.states().forEach(s -> {
            if (this.stateHandlers.put(s, h) != null) {
                throw new IllegalStateException("Duplicate state handler. state=" + s);
            }
        }));
    }

    @Override
    public void handle(Update update) {
        CallbackQuery callback = update.getCallbackQuery();
        User from = callback != null ? callback.getFrom() : update.hasMessage() ? update.getMessage().getFrom() : null;
        if (from == null) {
            log.debug("Update without sender dropped. updateId={}", update.getUpdateId());
            return;
        }
        long chatId = update.hasMessage() ? update.getMessage().getChatId()
                : callback.getMessage() != null ? callback.getMessage().getChatId() : from.getId();
        String toast = null;
        boolean failed = false;
        AppUser current = null;
        try {
            UpsertResult upsert = userService.upsertFromTelegram(from);
            current = upsert.user();
            userService.touch(current);
            BotContext ctx = new BotContext(current, chatId, update);
            // Yangi odamga xush kelibsiz xabari va onboarding'ni OnboardingListener allaqachon yuborgan
            boolean welcomed = upsert.created() && current.getRole() == Role.USER
                    && ctx.isCommand("start") && ctx.loginRequestId() == null;
            toast = welcomed ? null : route(ctx);
        } catch (RuntimeException e) {
            log.error(
                    "Update handling failed. updateId={}, telegramId={}, userId={}, role={}, state={}, "
                            + "action={}, error={}",
                    update.getUpdateId(),
                    from.getId(),
                    current == null ? null : current.getId(),
                    current == null ? null : current.getRole(),
                    current == null ? null : current.getState(),
                    describe(update),
                    ErrorLocation.of(e));
            failed = true;
        }
        if (callback != null) {
            try {
                api.answerCallbackQuery(callback.getId(), toast);
            } catch (RuntimeException e) {
                log.warn("Callback answer failed. error={}", e.getClass().getSimpleName());
            }
        }
        if (failed) {
            try {
                api.sendMessage(chatId, msg.t("error.generic"), null);
            } catch (RuntimeException e) {
                log.warn("Error message failed. error={}", e.getClass().getSimpleName());
            }
        }
    }

    /** Callback uchun toast matnini, xabar uchun null qaytaradi. */
    private String route(BotContext ctx) {
        if (ctx.user().getRole() == Role.BLOCKED) {
            blocked(ctx);
            return null;
        }
        if (ctx.callback() != null) {
            return routeCallback(ctx);
        }
        if (ctx.message() != null) {
            routeMessage(ctx);
        }
        return null;
    }

    private void blocked(BotContext ctx) {
        if (ctx.callback() != null) {
            return;
        }
        AccessGate gate = accessGate.getIfAvailable();
        if (gate == null) {
            log.debug("Blocked user message ignored, no AccessGate. userId={}", ctx.user().getId());
            return;
        }
        gate.handleBlocked(ctx);
    }

    private String routeCallback(BotContext ctx) {
        String raw = ctx.callback().getData();
        CallbackHandler handler = raw == null ? null : callbackHandlers.get(CallbackData.parse(raw).prefix());
        if (handler == null) {
            log.debug("No callback handler. data={}", raw);
            return null;
        }
        return handler.handle(ctx, CallbackData.parse(raw));
    }

    private void routeMessage(BotContext ctx) {
        AppUser user = ctx.user();
        String text = ctx.text();
        if (text != null && (text.startsWith("/") || keyboards.isMenuLabel(text))) {
            stateService.clear(user);
        } else if (user.getState() != UserState.IDLE) {
            if (text != null) {
                StateHandler handler = stateHandlers.get(user.getState());
                if (handler == null) {
                    log.debug("No state handler. userId={}, state={}", user.getId(), user.getState());
                } else {
                    handler.handle(ctx);
                }
                return;
            }
            if (ctx.message().hasPhoto()) {
                stateService.clear(user);
            }
        }
        messageHandlers.stream()
                .filter(h -> h.supports(ctx))
                .findFirst()
                .ifPresentOrElse(h -> h.handle(ctx), () -> log.debug("No message handler. userId={}", user.getId()));
    }

    /** Yangilanish turi; matn mazmuni yozilmaydi: callback kodi, buyruq nomi yoki faqat tur. */
    private String describe(Update update) {
        CallbackQuery callback = update.getCallbackQuery();
        if (callback != null) {
            return "callback:" + callback.getData();
        }
        if (!update.hasMessage()) {
            return "other";
        }
        String text = update.getMessage().getText();
        if (text == null) {
            return update.getMessage().hasPhoto() ? "photo" : "non-text";
        }
        if (text.startsWith("/")) {
            return "command:" + text.split("[ @]", 2)[0];
        }
        return keyboards.isMenuLabel(text) ? "menu:" + text : "text";
    }
}
