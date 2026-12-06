package org.platform.life_log.service.telegram.keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.records.MealRow;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
@Component
@RequiredArgsConstructor
public class Keyboards {

    private static final String HISTORY = "h";
    private static final int MAX_LABEL = 64;
    private static final List<String> MENU_KEYS = List.of(
            "menu.today", "menu.history", "menu.weight", "menu.profile", "menu.admin",
            "admin.menu.provider", "admin.menu.model", "admin.menu.people", "admin.menu.stats", "admin.menu.back");

    private final Msg msg;

    public ReplyKeyboardMarkup mainMenu(AppUser u) {
        List<KeyboardRow> rows = new ArrayList<>(List.of(
                row("menu.today", "menu.history"),
                row("menu.weight", "menu.profile")));
        if (u.getRole() == Role.ADMIN) {
            rows.add(row("menu.admin"));
        }
        return markup(rows);
    }

    public ReplyKeyboardMarkup adminMenu() {
        return markup(List.of(
                row("admin.menu.provider", "admin.menu.model"),
                row("admin.menu.people", "admin.menu.stats"),
                row("admin.menu.back")));
    }

    public InlineKeyboardMarkup history(DaySummary day, boolean hasNext) {
        List<InlineKeyboardRow> rows = new ArrayList<>(day.meals().stream()
                .map(m -> new InlineKeyboardRow(button(mealLabel(m), CallbackData.of(HISTORY, "v", m.mealId()))))
                .toList());
        long epochDay = day.date().toEpochDay();
        InlineKeyboardRow nav = new InlineKeyboardRow(
                button(msg.t("history.prev"), CallbackData.of(HISTORY, "d", epochDay - 1)));
        if (hasNext) {
            nav.add(button(msg.t("history.next"), CallbackData.of(HISTORY, "d", epochDay + 1)));
        }
        rows.add(nav);
        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }

    public InlineKeyboardMarkup mealDelete(long mealId) {
        return InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(
                        button(msg.t("history.delete"), CallbackData.of(HISTORY, "x", mealId))))
                .build();
    }

    public boolean isMenuLabel(String text) {
        return text != null && MENU_KEYS.stream().map(msg::t).anyMatch(text::equals);
    }

    private String mealLabel(MealRow m) {
        String label = msg.t(
                "history.meal_btn",
                msg.t("meal.type." + m.type().name()),
                m.title(),
                Numbers.group(m.kcal()));
        return label.length() > MAX_LABEL ? label.substring(0, MAX_LABEL - 1) + "…" : label;
    }

    private InlineKeyboardButton button(String label, CallbackData data) {
        return InlineKeyboardButton.builder()
                .text(label)
                .callbackData(data.encode())
                .build();
    }

    private KeyboardRow row(String... keys) {
        return new KeyboardRow(Stream.of(keys).map(msg::t).toArray(String[]::new));
    }

    private ReplyKeyboardMarkup markup(List<KeyboardRow> rows) {
        return ReplyKeyboardMarkup.builder().keyboard(rows).resizeKeyboard(true).isPersistent(true).build();
    }
}
