package org.platform.life_log.service.scheduling;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.entity.MealItem;
import org.platform.life_log.enums.MealStatus;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.telegram.MessageRef;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.repository.MealRepository;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.meal.NutritionCalculator;
import org.platform.life_log.service.telegram.mapper.DayCardRenderer;
import org.platform.life_log.service.telegram.mapper.ReportFormatter;
import org.platform.life_log.service.telegram.session.CardMessenger;
import org.platform.life_log.service.telegram.util.ButtonStyle;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.HtmlText;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:50
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EveningSummaryJob {

    private static final int MAX_LABEL = 64;
    private static final int TITLE_MAX = 30;

    private final AppUserRepository userRepository;
    private final MealRepository mealRepository;
    private final DailySummaryService summaryService;
    private final ReportFormatter formatter;
    private final DayCardRenderer dayCards;
    private final CardMessenger messenger;
    private final Msg msg;
    private final Clock clock;

    // Har daqiqada: siyrakroq bo'lsa 23:56–23:59 dagi eslatma yangi kunga o'tib ketib, hech qachon kelmaydi
    @Scheduled(cron = "${lifelog.jobs.evening-summary.cron:0 * * * * *}")
    public void run() {
        for (AppUser u : userRepository.findReminderCandidates(List.of(Role.USER, Role.ADMIN))) {
            try {
                process(u);
            } catch (RuntimeException e) {
                log.error("Evening summary failed. userId={}, error={}", u.getId(), e.getClass().getSimpleName());
            }
        }
    }

    private void process(AppUser u) {
        ZoneId zone;
        try {
            zone = ZoneId.of(u.getTimezone());
        } catch (DateTimeException e) {
            log.warn("Evening summary skipped, bad timezone. userId={}", u.getId());
            return;
        }
        ZonedDateTime now = ZonedDateTime.now(clock.withZone(zone));
        LocalDate today = now.toLocalDate();
        if (now.toLocalTime().isBefore(u.getReminderTime()) || today.equals(u.getLastReminderDate())) {
            return;
        }
        // Avval yozamiz: botni bloklagan foydalanuvchi har daqiqada qayta urinilmasin
        userRepository.updateLastReminderDate(u.getId(), today);
        DaySummary summary = summaryService.day(u, today);
        List<Meal> drafts = mealRepository.findByUserIdAndStatusAndLocalDateOrderByEatenAt(
                u.getId(),
                MealStatus.DRAFT,
                today);
        List<String> draftLines = new ArrayList<>();
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (Meal m : drafts) {
            String title = title(m);
            draftLines.add(msg.t(
                    "summary.draft_line",
                    msg.t("meal.type." + m.getMealType().name()),
                    HtmlText.escape(title),
                    Numbers.group(NutritionCalculator.totals(m.getItems()).kcal())));
            rows.add(new InlineKeyboardRow(ButtonStyle.success(InlineKeyboardButton.builder()
                    .text(cut(msg.t("summary.draft_btn", title)))
                    .callbackData(CallbackData.of("m", "s", m.getId()).encode())
                    .build())));
        }
        InlineKeyboardMarkup keyboard = rows.isEmpty() ? null : InlineKeyboardMarkup.builder().keyboard(rows).build();
        // Bugungi kun kartasi (bo'sh kunda ham: maqsad ko'rinadi) va ostida kun yakuni
        messenger.image(
                u.getTelegramId(),
                MessageRef.NONE,
                () -> dayCards.render(summary, true),
                formatter.eveningCaption(summary, draftLines),
                keyboard);
    }

    private String title(Meal meal) {
        String title = String.join(", ", meal.getItems().stream()
                .map(MealItem::getName)
                .toList());
        return title.length() > TITLE_MAX ? title.substring(0, TITLE_MAX - 1) + "…" : title;
    }

    private String cut(String label) {
        return label.length() > MAX_LABEL ? label.substring(0, MAX_LABEL - 1) + "…" : label;
    }
}
