package org.platform.life_log.service.telegram.mapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.UsageSummary;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:10
 */
@Component
@RequiredArgsConstructor
public class StatsFormatter {

    private static final int TELEGRAM_LIMIT = 4096;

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
        List<String> tail = new ArrayList<>();
        tail.add("");
        tail.add(msg.t("admin.stats_models_title"));
        models.forEach((key, s) -> tail.add(msg.t(
                "admin.stats_model_line",
                key,
                Numbers.group(s.requests()),
                cost(s.costUsd()))));
        tail.add("");
        tail.add(msg.t("admin.stats_fee_note"));

        String fixed = String.join("\n", head) + "\n" + String.join("\n", tail);
        int budget = TELEGRAM_LIMIT - fixed.length() - msg.t("admin.stats_more").length() - 2;
        List<String> userLines = new ArrayList<>();
        for (Map.Entry<AppUser, UsageSummary> e : users.entrySet()) {
            String line = msg.t(
                    "admin.stats_user_line",
                    name(e.getKey()),
                    Numbers.group(e.getValue().requests()),
                    cost(e.getValue().costUsd()));
            budget -= line.length() + 1;
            if (budget < 0) {
                userLines.add(msg.t("admin.stats_more"));
                break;
            }
            userLines.add(line);
        }
        head.addAll(userLines);
        head.addAll(tail);
        return String.join("\n", head);
    }

    private String overallLine(String key, UsageSummary s) {
        return msg.t(
                key,
                Numbers.group(s.requests()),
                Numbers.group(s.inputTokens()),
                Numbers.group(s.outputTokens()),
                cost(s.costUsd()));
    }

    private String cost(BigDecimal cost) {
        return cost == null ? msg.t("admin.none") : "$" + cost.setScale(4, RoundingMode.HALF_UP).toPlainString();
    }

    private String name(AppUser u) {
        String full = ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                + (u.getLastName() == null ? "" : u.getLastName())).trim();
        if (!full.isEmpty()) {
            return full;
        }
        return u.getUsername() == null ? msg.t("admin.none") : "@" + u.getUsername();
    }
}
