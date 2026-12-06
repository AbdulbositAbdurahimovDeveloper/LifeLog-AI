package org.platform.life_log.utils;

import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/12/26 10:00
 *
 * Foydalanuvchiga ko'rinadigan sana: "6 dekabr 2026 yil" (oy nomlari messages_uz.properties da).
 */
@Component
@RequiredArgsConstructor
public class DateText {

    private final Msg msg;

    /** "6 dekabr 2026 yil" */
    public String full(LocalDate date) {
        return msg.t(
                "date.full",
                String.valueOf(date.getDayOfMonth()),
                month(date),
                String.valueOf(date.getYear()));
    }

    /** "6 dekabr" (tugmalar uchun) */
    public String shortDay(LocalDate date) {
        return msg.t(
                "date.short",
                String.valueOf(date.getDayOfMonth()),
                month(date));
    }

    private String month(LocalDate date) {
        return msg.t("date.month." + date.getMonthValue());
    }
}
