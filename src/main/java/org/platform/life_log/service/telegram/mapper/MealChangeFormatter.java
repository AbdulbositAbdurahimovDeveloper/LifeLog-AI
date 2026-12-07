package org.platform.life_log.service.telegram.mapper;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.enums.GramsSource;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.service.meal.NutritionCalculator;
import org.platform.life_log.utils.DateText;
import org.platform.life_log.utils.HtmlText;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 21:20
 *
 * Ovqat saqlanganda yoki o'chirilganda karta o'rniga chiqadigan xulosa (Telegram HTML): qaysi ovqat, qachon,
 * qaysi taomlar va kunning kaloriyasi qanchadan qanchaga o'zgardi.
 */
@Component
@RequiredArgsConstructor
public class MealChangeFormatter {

    // Rasm izohi 1024 belgi: uzun ro'yxat qisqartiriladi
    private static final int MAX_ITEMS = 15;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final ReportFormatter reports;
    private final DateText dates;
    private final Msg msg;

    /** after: saqlangandan keyingi kun (shu ovqat ichida). */
    public String saved(Meal meal, DaySummary after, LocalDate today, ZoneId zone) {
        int kcal = NutritionCalculator.totals(meal.getItems()).kcal();
        return render(
                "meal.change.saved_title",
                "meal.change.added",
                meal,
                after.totals().kcal() - kcal,
                after,
                today,
                zone);
    }

    /** after: o'chirilgandan keyingi kun (shu ovqatsiz). */
    public String deleted(Meal meal, DaySummary after, LocalDate today, ZoneId zone) {
        int kcal = NutritionCalculator.totals(meal.getItems()).kcal();
        return render(
                "meal.change.deleted_title",
                "meal.change.removed",
                meal,
                after.totals().kcal() + kcal,
                after,
                today,
                zone);
    }

    private String render(
            String titleKey,
            String changeKey,
            Meal meal,
            int before,
            DaySummary after,
            LocalDate today,
            ZoneId zone) {
        List<String> lines = new ArrayList<>();
        lines.add(msg.t(titleKey, HtmlText.escape(msg.t("meal.type." + meal.getMealType().name()))));
        lines.add(msg.t("meal.change.when", when(meal, zone)));
        lines.add("");
        List<MealItem> items = meal.getItems();
        items.stream().limit(MAX_ITEMS).forEach(item -> lines.add(itemLine(item)));
        if (items.size() > MAX_ITEMS) {
            lines.add(msg.t("card.more", String.valueOf(items.size() - MAX_ITEMS)));
        }
        lines.add("");
        int kcal = NutritionCalculator.totals(items).kcal();
        lines.add(msg.t(changeKey, Numbers.group(kcal)));
        String day = after.date().equals(today) ? msg.t("meal.change.today") : dates.shortDay(after.date());
        int now = after.totals().kcal();
        lines.add(after.target().isPresent()
                ? msg.t(
                        "meal.change.day_target",
                        day,
                        Numbers.group(before),
                        Numbers.group(now),
                        Numbers.group(after.target().getAsInt()))
                : msg.t(
                        "meal.change.day",
                        day,
                        Numbers.group(before),
                        Numbers.group(now)));
        reports.statusLine(after).ifPresent(status -> lines.add(msg.t("meal.change.status", status)));
        return String.join("\n", lines);
    }

    // "7 dekabr 2026 yil, 20:14": qachon yuborilgan (ovqat sanasi bilan)
    private String when(Meal meal, ZoneId zone) {
        String time = meal.getEatenAt() == null ? "" : ", " + TIME.format(meal.getEatenAt().atZone(zone));
        return dates.full(meal.getLocalDate()) + time;
    }

    private String itemLine(MealItem item) {
        return msg.t(
                "meal.change.item",
                HtmlText.escape(item.getName()),
                item.getGramsSource() == GramsSource.ESTIMATED ? "~" : "",
                item.getGrams().stripTrailingZeros().toPlainString(),
                Numbers.group(NutritionCalculator.itemKcal(item)));
    }
}
