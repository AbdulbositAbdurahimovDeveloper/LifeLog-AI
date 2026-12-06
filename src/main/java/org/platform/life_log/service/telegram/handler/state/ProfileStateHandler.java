package org.platform.life_log.service.telegram.handler.state;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.OptionalDouble;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.ProfileField;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.records.ManualTargetResult;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.service.telegram.handler.contract.StateHandler;
import org.platform.life_log.service.telegram.session.ProfileFlow;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.NumberInput;
import org.springframework.stereotype.Component;

/**
 * Noto'g'ri yoki chegaradan tashqari qiymatda holat saqlanadi: foydalanuvchi qayta yozadi.
 *
 * Created by: Abdulbosit
 * DateTime: 12/8/26 11:40
 */
@Component
@RequiredArgsConstructor
public class ProfileStateHandler implements StateHandler {

    private static final int MIN_AGE = 5;
    private static final int MAX_AGE = 100;
    private static final int MIN_HEIGHT = 100;
    private static final int MAX_HEIGHT = 250;
    private static final int MIN_WEIGHT = 25;
    private static final int MAX_WEIGHT = 300;
    private static final int MIN_TARGET = 800;
    private static final int MAX_TARGET = 6000;
    private static final int MAX_ZONE_LENGTH = 64;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("H:mm");

    private final ProfileService profileService;
    private final ProfileFlow flow;
    private final TelegramApi api;
    private final Msg msg;

    @Override
    public Set<UserState> states() {
        return Set.of(
                UserState.PROFILE_AGE,
                UserState.PROFILE_HEIGHT,
                UserState.PROFILE_WEIGHT,
                UserState.PROFILE_MANUAL_TARGET,
                UserState.PROFILE_TIMEZONE,
                UserState.PROFILE_REMINDER_TIME);
    }

    @Override
    public void handle(BotContext ctx) {
        AppUser u = ctx.user();
        switch (u.getState()) {
            case PROFILE_AGE -> whole(ctx, MIN_AGE, MAX_AGE).ifPresent(v -> {
                profileService.setAge(u, (int) v);
                flow.saved(
                        u,
                        ctx.chatId(),
                        null,
                        ProfileField.AGE);
            });
            case PROFILE_HEIGHT -> whole(ctx, MIN_HEIGHT, MAX_HEIGHT).ifPresent(v -> {
                profileService.setHeight(u, (int) v);
                flow.saved(
                        u,
                        ctx.chatId(),
                        null,
                        ProfileField.HEIGHT);
            });
            case PROFILE_WEIGHT -> decimal(ctx, MIN_WEIGHT, MAX_WEIGHT).ifPresent(v -> {
                profileService.setWeight(u, BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP));
                flow.saved(
                        u,
                        ctx.chatId(),
                        null,
                        ProfileField.WEIGHT);
            });
            case PROFILE_MANUAL_TARGET -> whole(ctx, MIN_TARGET, MAX_TARGET)
                    .ifPresent(v -> manual(ctx, (int) v));
            case PROFILE_TIMEZONE -> timezone(ctx);
            case PROFILE_REMINDER_TIME -> reminder(ctx);
            default -> {
            }
        }
    }

    private void manual(BotContext ctx, int kcal) {
        ManualTargetResult result = profileService.setManualTarget(ctx.user(), kcal);
        if (result.belowFloor()) {
            api.sendMessage(ctx.chatId(), msg.t("profile.target_below_floor"), null);
        }
        flow.saved(
                ctx.user(),
                ctx.chatId(),
                null,
                ProfileField.TARGET);
    }

    private void timezone(BotContext ctx) {
        String text = ctx.text().trim();
        try {
            if (text.length() > MAX_ZONE_LENGTH) {
                throw new DateTimeException("too long");
            }
            profileService.setTimezone(ctx.user(), ZoneId.of(text).getId());
        } catch (DateTimeException e) {
            api.sendMessage(ctx.chatId(), msg.t("profile.invalid_timezone"), null);
            return;
        }
        flow.saved(
                ctx.user(),
                ctx.chatId(),
                null,
                ProfileField.TIMEZONE);
    }

    private void reminder(BotContext ctx) {
        LocalTime time;
        try {
            time = LocalTime.parse(ctx.text().trim(), TIME);
        } catch (DateTimeParseException e) {
            api.sendMessage(ctx.chatId(), msg.t("profile.invalid_time"), null);
            return;
        }
        profileService.setReminderTime(ctx.user(), time);
        flow.saved(
                ctx.user(),
                ctx.chatId(),
                null,
                ProfileField.REMINDER);
    }

    private OptionalDouble whole(BotContext ctx, int min, int max) {
        return number(
                ctx,
                min,
                max,
                true);
    }

    private OptionalDouble decimal(BotContext ctx, int min, int max) {
        return number(
                ctx,
                min,
                max,
                false);
    }

    // Noto'g'ri raqam yoki oraliqdan tashqari qiymatda javob yuboriladi va bo'sh qaytadi
    private OptionalDouble number(
            BotContext ctx,
            int min,
            int max,
            boolean whole) {
        OptionalDouble value = NumberInput.parse(ctx.text());
        if (value.isEmpty() || whole && value.getAsDouble() % 1 != 0) {
            api.sendMessage(ctx.chatId(), msg.t("input.invalid_number"), null);
            return OptionalDouble.empty();
        }
        if (value.getAsDouble() < min || value.getAsDouble() > max) {
            api.sendMessage(
                    ctx.chatId(),
                    msg.t(
                            "input.out_of_range",
                            String.valueOf(min),
                            String.valueOf(max)),
                    null);
            return OptionalDouble.empty();
        }
        return value;
    }
}
