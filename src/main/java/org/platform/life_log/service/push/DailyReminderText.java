package org.platform.life_log.service.push;

import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

/**
 * Kunlik eslatma matni: kun holatiga qarab ohangi o'zgaradi, tanbeh berilmaydi.
 * <p>
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:22
 */
@Component
@RequiredArgsConstructor
public class DailyReminderText {

    // me'yorning shu foizidan kami: ovqatning bir qismi yozilmagan bo'lishi mumkin, maqtov o'rinsiz
    private static final int LITTLE_PERCENT = 60;
    // shu foizgacha oshgani ham "me'yorida" hisoblanadi
    private static final int NEAR_PERCENT = 5;

    private final Msg msg;

    public record Text(String title, String body) {
    }

    /** drafts — bugungi saqlanmagan ovqatlar soni. */
    public Text of(DaySummary day, int drafts) {
        if (day.meals().isEmpty()) {
            return drafts == 0 ? text("empty") : text("drafts", drafts);
        }
        int kcal = day.totals().kcal();
        int target = day.target().orElse(0);
        Text text = text(tone(day, kcal, target), Numbers.group(kcal), Numbers.group(target), Numbers.group(Math.abs(kcal - target)));
        return drafts == 0 ? text : new Text(text.title(), msg.t("push.day.drafts_more", text.body(), drafts));
    }

    private String tone(DaySummary day, int kcal, int target) {
        if (day.target().isEmpty()) {
            return "no_target";
        }
        if (kcal * 100L < (long) target * LITTLE_PERCENT) {
            return "little";
        }
        if (day.goal() == Goal.GAIN) {
            return kcal < target ? "gain" : "reached";
        }
        return kcal * 100L <= target * (100L + NEAR_PERCENT) ? "good" : "over";
    }

    private Text text(String tone, Object... args) {
        return new Text(msg.t("push.day." + tone + ".title"), msg.t("push.day." + tone + ".body", args));
    }
}
