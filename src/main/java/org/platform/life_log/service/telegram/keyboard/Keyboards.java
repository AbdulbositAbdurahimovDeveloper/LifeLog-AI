package org.platform.life_log.service.telegram.keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
@Component
@RequiredArgsConstructor
public class Keyboards {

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

    public boolean isMenuLabel(String text) {
        return text != null && MENU_KEYS.stream().map(msg::t).anyMatch(text::equals);
    }

    private KeyboardRow row(String... keys) {
        return new KeyboardRow(Stream.of(keys).map(msg::t).toArray(String[]::new));
    }

    private ReplyKeyboardMarkup markup(List<KeyboardRow> rows) {
        return ReplyKeyboardMarkup.builder().keyboard(rows).resizeKeyboard(true).isPersistent(true).build();
    }
}
