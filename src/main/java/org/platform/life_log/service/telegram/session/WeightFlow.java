package org.platform.life_log.service.telegram.session;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.UserState;
import org.platform.life_log.payload.records.WeightProgress;
import org.platform.life_log.payload.telegram.BotContext;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.contract.UserStateService;
import org.platform.life_log.service.contract.WeightService;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.NumberInput;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

/**
 * /vazn buyrug'i va WEIGHT_INPUT holati bir xil kiritishdan o'tadi.
 *
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:30
 */
@Component
@RequiredArgsConstructor
public class WeightFlow {

    private static final int MIN_KG = 25;
    private static final int MAX_KG = 300;

    private final WeightService weightService;
    private final ProfileService profileService;
    private final UserStateService stateService;
    private final TelegramApi api;
    private final Msg msg;

    public void prompt(BotContext ctx) {
        AppUser u = ctx.user();
        BigDecimal last = profileService.getOrCreate(u).getWeightKg();
        if (last != null) {
            api.sendMessage(ctx.chatId(), msg.t("weight.last", plain(last)), null);
        } else {
            api.sendMessage(ctx.chatId(), msg.t("weight.none"), null);
        }
        api.sendMessage(ctx.chatId(), msg.t("weight.prompt"), null);
        stateService.set(u, UserState.WEIGHT_INPUT, Map.of());
    }

    /** Noto'g'ri yoki oraliqdan tashqari qiymatda javob yuboriladi, holatga tegilmaydi. */
    public boolean submit(BotContext ctx, String raw) {
        OptionalDouble value = NumberInput.parse(raw);
        if (value.isEmpty()) {
            api.sendMessage(ctx.chatId(), msg.t("input.invalid_number"), null);
            return false;
        }
        if (value.getAsDouble() < MIN_KG || value.getAsDouble() > MAX_KG) {
            api.sendMessage(
                    ctx.chatId(),
                    msg.t(
                            "input.out_of_range",
                            String.valueOf(MIN_KG),
                            String.valueOf(MAX_KG)),
                    null);
            return false;
        }
        WeightProgress p = weightService.log(
                ctx.user(),
                BigDecimal.valueOf(value.getAsDouble()).setScale(2, RoundingMode.HALF_UP));
        api.sendMessage(ctx.chatId(), reply(p), null);
        return true;
    }

    private String reply(WeightProgress p) {
        List<String> lines = new ArrayList<>();
        lines.add(msg.t("weight.saved", plain(p.current())));
        if (p.changeSinceFirst() != null) {
            lines.add(msg.t("weight.change_first", signed(p.changeSinceFirst())));
        }
        if (p.changeSince7Days() != null) {
            lines.add(msg.t("weight.change_7d", signed(p.changeSince7Days())));
        }
        p.newTarget().ifPresent(t -> lines.add(msg.t("weight.new_target", Numbers.group(t))));
        return String.join("\n", lines);
    }

    private String plain(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString();
    }

    private String signed(BigDecimal v) {
        String s = plain(v.abs());
        return v.signum() < 0 ? "−" + s : "+" + s;
    }
}
