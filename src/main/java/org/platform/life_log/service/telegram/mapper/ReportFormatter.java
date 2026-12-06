package org.platform.life_log.service.telegram.mapper;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.records.MealTotals;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 10:00
 */
@Component
@RequiredArgsConstructor
public class ReportFormatter {

    private static final DateTimeFormatter FULL_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd.MM");
    private static final int BAR_CELLS = 10;
    private static final String FILLED = "█";
    private static final String EMPTY = "░";

    private final Msg msg;

    public String day(DaySummary s, boolean today) {
        String title = today
                ? msg.t("report.today_title")
                : msg.t("report.day_title", s.date().format(FULL_DATE));
        if (s.meals().isEmpty()) {
            return title + "\n\n" + msg.t("report.empty_day");
        }
        MealTotals totals = s.totals();
        List<String> lines = new ArrayList<>(List.of(
                title,
                "",
                typeLine(s),
                totalLine(s)));
        remainingLine(s).ifPresent(lines::add);
        lines.add(msg.t(
                "report.macros",
                String.valueOf(totals.protein()),
                String.valueOf(totals.fat()),
                String.valueOf(totals.carbs())));
        return String.join("\n", lines);
    }

    public String week(List<DaySummary> days) {
        List<String> lines = new ArrayList<>();
        lines.add(msg.t("report.week_title"));
        lines.add("");
        days.forEach(d -> lines.add(weekLine(d)));
        int average = (int) Math.round(days.stream()
                .filter(d -> !d.meals().isEmpty())
                .mapToInt(d -> d.totals().kcal())
                .average()
                .orElse(0));
        lines.add("");
        lines.add(msg.t("report.week_avg", Numbers.group(average)));
        return String.join("\n", lines);
    }

    private String typeLine(DaySummary s) {
        return String.join(" · ", s.kcalByType().entrySet().stream()
                .map(e -> msg.t(
                        "report.type_line",
                        msg.t("meal.type." + e.getKey().name()),
                        Numbers.group(e.getValue())))
                .toList());
    }

    private String totalLine(DaySummary s) {
        String total = Numbers.group(s.totals().kcal());
        if (s.target().isEmpty()) {
            return msg.t("report.total", total);
        }
        return msg.t(
                "report.total_target",
                total,
                Numbers.group(s.target().getAsInt()),
                msg.t("profile.goal." + goal(s).name()));
    }

    // Maqsad yo'q (null) bo'lsa, saqlash qoidasi
    private Optional<String> remainingLine(DaySummary s) {
        if (s.target().isEmpty()) {
            return java.util.Optional.empty();
        }
        int diff = s.totals().kcal() - s.target().getAsInt();
        String amount = Numbers.group(Math.abs(diff));
        if (goal(s) == Goal.GAIN) {
            return java.util.Optional.of(msg.t(diff < 0 ? "report.missing" : "report.reached", amount));
        }
        return java.util.Optional.of(msg.t(diff <= 0 ? "report.remaining" : "report.over", amount));
    }

    private Goal goal(DaySummary s) {
        return s.goal() == null ? Goal.MAINTAIN : s.goal();
    }

    private String weekLine(DaySummary d) {
        String date = d.date().format(SHORT_DATE);
        String kcal = Numbers.group(d.totals().kcal());
        if (d.target().isEmpty()) {
            return msg.t("report.week_line", date, kcal);
        }
        return msg.t(
                "report.week_line_bar",
                date,
                kcal,
                bar(d.totals().kcal(), d.target().getAsInt()));
    }

    private String bar(int total, int target) {
        int filled = Math.min(BAR_CELLS, (int) Math.round((double) total / target * BAR_CELLS));
        return FILLED.repeat(filled) + EMPTY.repeat(BAR_CELLS - filled);
    }
}
