package org.platform.life_log.service.telegram.mapper;

import java.time.LocalDate;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.service.contract.DailySummaryService;
import org.platform.life_log.service.telegram.keyboard.Keyboards;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

/**
 * Created by: Abdulbosit
 * DateTime: 12/10/26 18:00
 *
 * Tarix tugmalari: "oldingi/keyingi" faqat ma'lumoti bor kunlarga o'tadi (bo'sh kunlar o'tkazib yuboriladi),
 * ma'lumot yo'q tomonda tugma chiqmaydi.
 */
@Component
@RequiredArgsConstructor
public class HistoryKeyboard {

    private final DailySummaryService summaryService;
    private final Keyboards keyboards;

    public InlineKeyboardMarkup of(AppUser u, DaySummary day, LocalDate today) {
        Optional<LocalDate> previous = summaryService.previousDayWithMeals(u, day.date());
        Optional<LocalDate> next = day.date().isBefore(today)
                ? Optional.of(summaryService.nextDayWithMeals(u, day.date(), today).orElse(today))
                : Optional.empty();
        return keyboards.history(day, previous, next);
    }
}
