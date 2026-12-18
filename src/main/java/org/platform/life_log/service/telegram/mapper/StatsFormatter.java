package org.platform.life_log.service.telegram.mapper;

import java.util.Objects;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.UsageSummary;
import org.platform.life_log.utils.HtmlText;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:10
 *
 * Statistika rasmi ostidagi izoh (Telegram HTML).
 */
@Component
@RequiredArgsConstructor
public class StatsFormatter {

    // Rasm izohi chegarasi (teglarsiz ko'rinadigan matn bo'yicha)
    private static final int CAPTION_LIMIT = 1024;

    // Arabcha/forscha ism qator boshida bo'lsa Telegram butun qatorni o'ngdan chapga teskari chiqaradi:
    // qator chapdan-o'ngga belgilanadi, ism esa alohida (izolyatsiya) qilinadi
    private static final String LTR = "‎";
    private static final String ISOLATE = "⁨";
    private static final String END_ISOLATE = "⁩";

    private final Msg msg;

    // users: xarajat bo'yicha tartiblangan; sig'masa oxiridagi qatorlar tashlanadi
    public String format(
            UsageSummary today,
            UsageSummary month,
            UsageSummary total,
            Map<AppUser, UsageSummary> users,
            Map<String, UsageSummary> models) {
        List<String> head = new ArrayList<>(List.of(
                msg.t("admin.stats_title"),
                "",
                overallLine("admin.stats_today", today),
                overallLine("admin.stats_month", month),
                overallLine("admin.stats_total", total),
                "",
                msg.t("admin.stats_users_title")));
        if (users.isEmpty()) {
            head.add(msg.t("admin.stats_nobody"));
        }
        List<String> tail = new ArrayList<>();
        tail.add("");
        tail.add(msg.t("admin.stats_models_title"));
        if (models.isEmpty()) {
            tail.add(msg.t("admin.stats_nobody"));
        }
        models.forEach((key, s) -> tail.add(msg.t(
                "admin.stats_model_line",
                HtmlText.escape(key),
                Numbers.group(s.requests()),
                cost(s.costUsd()))));
        tail.add("");
        tail.add(msg.t("admin.stats_fee_note"));

        int budget = CAPTION_LIMIT - visible(head) - visible(tail) - visible(List.of(msg.t("admin.stats_more")));
        int rank = 0;
        for (Map.Entry<AppUser, UsageSummary> e : users.entrySet()) {
            String line = LTR + msg.t(
                    "admin.stats_user_line",
                    String.valueOf(++rank),
                    ISOLATE + HtmlText.escape(name(e.getKey())) + END_ISOLATE,
                    Numbers.group(e.getValue().requests()),
                    cost(e.getValue().costUsd()));
            budget -= visible(List.of(line));
            if (budget < 0) {
                head.add(msg.t("admin.stats_more"));
                break;
            }
            head.add(line);
        }
        head.addAll(tail);
        return String.join("\n", head);
    }

    private String overallLine(String key, UsageSummary s) {
        return msg.t(
                key,
                Numbers.group(s.requests()),
                Numbers.group(s.inputTokens()),
                Numbers.group(s.outputTokens()),
                // So'rov bo'lmasa narx noma'lum emas, nol
                cost(s.requests() == 0 ? BigDecimal.ZERO : s.costUsd()));
    }

    private String cost(BigDecimal cost) {
        return cost == null
                ? msg.t("admin.stats_no_cost")
                : "$" + cost.setScale(4, RoundingMode.HALF_UP).toPlainString();
    }

    private String name(AppUser u) {
        String full = ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                + (u.getLastName() == null ? "" : u.getLastName())).trim();
        if (!full.isEmpty()) {
            return full;
        }
        return u.getUsername() == null ? Objects.toString(u.getTelegramId(), "—") : "@" + u.getUsername();
    }

    // Telegram chegarani teglarsiz matn bo'yicha sanaydi (+1 qator oxiri)
    private static int visible(List<String> lines) {
        return lines.stream()
                .mapToInt(l -> l.replaceAll("<[^>]+>", "").replaceAll("&\\w+;", "x").length() + 1)
                .sum();
    }
}
