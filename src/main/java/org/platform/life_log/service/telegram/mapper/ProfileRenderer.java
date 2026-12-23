package org.platform.life_log.service.telegram.mapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.enums.ActivityLevel;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.enums.ProfileField;
import org.platform.life_log.enums.Sex;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.telegram.util.ButtonStyle;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

/**
 * Created by: Abdulbosit
 * DateTime: 12/8/26 10:40
 */
@Component
@RequiredArgsConstructor
public class ProfileRenderer {

    public static final String PREFIX = "p";
    public static final String SEX = "sex";
    public static final String ACTIVITY = "act";
    public static final String GOAL = "goal";
    public static final String OK = "ok";
    public static final String MANUAL = "man";
    public static final String LATER = "later";
    public static final String EDIT = "edit";
    public static final String MENU = "menu";
    public static final String AUTO = "auto";
    public static final String TIMEZONE = "tz";
    public static final String OTHER = "other";
    public static final String REMINDER = "rem";
    public static final String OFF = "off";
    public static final String REMINDER_HOURS = "rh";
    public static final String REMINDER_MINUTES = "rm";
    public static final String REMINDER_TIME = "rt";
    public static final String WEIGHT_FIX = "wf";
    public static final String WEIGHT_NEW = "wn";
    private static final int PICKER_ROW = 4;

    private static final List<String> ZONES = List.of(
            "Asia/Tashkent",
            "Europe/Moscow",
            "Asia/Dubai",
            "Europe/Istanbul",
            "Asia/Seoul");

    private final ProfileService profileService;
    private final Msg msg;

    public RenderedCard sex(boolean onboarding) {
        InlineKeyboardRow row = new InlineKeyboardRow();
        for (Sex sex : Sex.values()) {
            row.add(button(msg.t("profile.sex." + sex.name()), CallbackData.of(PREFIX, SEX, sex.name())));
        }
        return card(msg.t("profile.ask_sex"), onboarding, row);
    }

    /** Vazn o'zgardi: xatoni to'g'rilashmi yoki yangi o'lchovmi. Yozilgan kg tugmaning o'zida turadi. */
    public RenderedCard weightChange(BigDecimal before, BigDecimal kg) {
        String value = plain(kg);
        return card(
                msg.t("profile.weight_change", plain(before), value),
                false,
                new InlineKeyboardRow(button(
                        msg.t("profile.btn.weight_fix"),
                        CallbackData.of(PREFIX, WEIGHT_FIX, value))),
                new InlineKeyboardRow(button(
                        msg.t("profile.btn.weight_new"),
                        CallbackData.of(PREFIX, WEIGHT_NEW, value))));
    }

    public RenderedCard activity(boolean onboarding) {
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (ActivityLevel level : ActivityLevel.values()) {
            rows.add(new InlineKeyboardRow(button(
                    msg.t("profile.activity." + level.name()),
                    CallbackData.of(PREFIX, ACTIVITY, level.name()))));
        }
        return card(msg.t("profile.ask_activity"), onboarding, rows.toArray(InlineKeyboardRow[]::new));
    }

    public RenderedCard goal(boolean onboarding) {
        InlineKeyboardRow row = new InlineKeyboardRow();
        for (Goal goal : Goal.values()) {
            row.add(button(msg.t("profile.goal." + goal.name()), CallbackData.of(PREFIX, GOAL, goal.name())));
        }
        return card(msg.t("profile.ask_goal"), onboarding, row);
    }

    public RenderedCard norm(int kcal) {
        return card(
                msg.t("profile.norm_card", String.valueOf(kcal)),
                true,
                new InlineKeyboardRow(
                        ButtonStyle.success(button(msg.t("profile.btn.accept"), CallbackData.of(PREFIX, OK))),
                        button(msg.t("profile.btn.manual"), CallbackData.of(PREFIX, MANUAL))));
    }

    /** Matnli javob so'raydigan karta: onboarding'da "Keyinroq" tugmasi bilan. */
    public RenderedCard prompt(String key, boolean onboarding) {
        return card(msg.t(key), onboarding);
    }

    public RenderedCard targetPrompt(boolean onboarding, boolean manual) {
        if (onboarding || !manual) {
            return prompt("profile.ask_target", onboarding);
        }
        return card(
                msg.t("profile.ask_target"),
                false,
                new InlineKeyboardRow(button(msg.t("profile.btn.auto"), CallbackData.of(PREFIX, AUTO))));
    }

    /**
     * Eslatma soati tugmalardan tanlanadi (yozishda xato ko'p edi): 2 sahifa, 01–12 va 13–24 (24 = 00).
     * current: hozirgi eslatma matni ("21:00" yoki "o'chirilgan").
     */
    public RenderedCard reminderHours(int page, String current) {
        List<InlineKeyboardButton> hours = IntStream.rangeClosed(1, 12)
                .map(i -> page == 0 ? i : (i + 12) % 24)
                .mapToObj(hour -> button(twoDigits(hour), CallbackData.of(PREFIX, REMINDER_MINUTES, hour)))
                .toList();
        List<InlineKeyboardRow> rows = new ArrayList<>(pickerRows(hours));
        rows.add(new InlineKeyboardRow(page == 0
                ? button(msg.t("profile.btn.hours_pm"), CallbackData.of(PREFIX, REMINDER_HOURS, 1))
                : button(msg.t("profile.btn.hours_am"), CallbackData.of(PREFIX, REMINDER_HOURS, 0))));
        rows.add(new InlineKeyboardRow(button(
                msg.t("profile.btn.reminder_off"),
                CallbackData.of(PREFIX, REMINDER, OFF))));
        return new RenderedCard(msg.t("profile.ask_reminder", current), markup(rows));
    }

    /** Tanlangan soatning daqiqasi: 00, 05 … 55 (tugmada to'liq vaqt). */
    public RenderedCard reminderMinutes(int hour) {
        List<InlineKeyboardButton> minutes = IntStream.iterate(0, minute -> minute < 60, minute -> minute + 5)
                .mapToObj(minute -> button(
                        twoDigits(hour) + ":" + twoDigits(minute),
                        CallbackData.of(PREFIX, REMINDER_TIME, hour, minute)))
                .toList();
        List<InlineKeyboardRow> rows = new ArrayList<>(pickerRows(minutes));
        rows.add(new InlineKeyboardRow(button(
                msg.t("profile.btn.back"),
                CallbackData.of(PREFIX, REMINDER_HOURS, hourPage(hour)))));
        return new RenderedCard(msg.t("profile.ask_reminder_minute", twoDigits(hour)), markup(rows));
    }

    /** Soat qaysi sahifada: 1–12 birinchi, 13–23 va 0 ikkinchi. */
    public static int hourPage(int hour) {
        return hour >= 1 && hour <= 12 ? 0 : 1;
    }

    public RenderedCard timezones() {
        List<InlineKeyboardRow> rows = new ArrayList<>(ZONES.stream()
                .map(zone -> new InlineKeyboardRow(button(zone, CallbackData.of(PREFIX, TIMEZONE, zone))))
                .toList());
        rows.add(new InlineKeyboardRow(button(
                msg.t("profile.btn.other"),
                CallbackData.of(PREFIX, TIMEZONE, OTHER))));
        return new RenderedCard(msg.t("profile.ask_timezone"), markup(rows));
    }

    /** Rasm ostidagi izoh (Telegram HTML) va bitta "Ma'lumotni tahrirlash" tugmasi. */
    public RenderedCard view(AppUser u, UserProfile p) {
        return new RenderedCard(msg.t("profile.caption", values(u, p)), editButton());
    }

    /** Rasm chizilmasa yoki yuborilmasa: HTML'siz oddiy matn (xabar parse_mode'siz yuboriladi). */
    public RenderedCard plainView(AppUser u, UserProfile p) {
        return new RenderedCard(msg.t("profile.view", values(u, p)), editButton());
    }

    /** "Ma'lumotni tahrirlash" bosilgandan keyin chiqadigan maydon tugmalari. */
    public InlineKeyboardMarkup fields() {
        List<InlineKeyboardRow> rows = new ArrayList<>();
        InlineKeyboardRow row = new InlineKeyboardRow();
        for (ProfileField field : ProfileField.values()) {
            row.add(button(msg.t("profile.edit." + field.name()), CallbackData.of(PREFIX, EDIT, field.name())));
            if (row.size() == 2) {
                rows.add(row);
                row = new InlineKeyboardRow();
            }
        }
        if (!row.isEmpty()) {
            rows.add(row);
        }
        return markup(rows);
    }

    private InlineKeyboardMarkup editButton() {
        return markup(List.of(new InlineKeyboardRow(ButtonStyle.primary(button(
                msg.t("profile.btn.edit_menu"),
                CallbackData.of(PREFIX, MENU))))));
    }

    private Object[] values(AppUser u, UserProfile p) {
        String none = msg.t("profile.none");
        return new Object[] {
                p.getSex() == null ? none : msg.t("profile.sex." + p.getSex().name()),
                p.getBirthYear() == null ? none : String.valueOf(profileService.age(p)),
                p.getHeightCm() == null ? none : msg.t("profile.unit.cm", String.valueOf(p.getHeightCm())),
                p.getWeightKg() == null ? none : msg.t("profile.unit.kg", plain(p.getWeightKg())),
                p.getActivity() == null ? none : msg.t("profile.activity." + p.getActivity().name()),
                p.getGoal() == null ? none : msg.t("profile.goal." + p.getGoal().name()),
                target(p, none),
                u.getTimezone(),
                u.isReminderEnabled() ? u.getReminderTime().toString() : msg.t("profile.reminder_off")};
    }

    private String plain(BigDecimal kg) {
        return kg.stripTrailingZeros().toPlainString();
    }

    private String target(UserProfile p, String none) {
        if (p.getDailyTargetKcal() == null) {
            return none;
        }
        return msg.t(
                p.isTargetManual() ? "profile.unit.kcal_manual" : "profile.unit.kcal",
                String.valueOf(p.getDailyTargetKcal()));
    }

    // Onboarding'da har qadamga "Keyinroq" qo'shiladi
    private RenderedCard card(String text, boolean onboarding, InlineKeyboardRow... rows) {
        List<InlineKeyboardRow> all = new ArrayList<>(List.of(rows));
        if (onboarding) {
            all.add(new InlineKeyboardRow(button(msg.t("profile.btn.later"), CallbackData.of(PREFIX, LATER))));
        }
        return new RenderedCard(text, all.isEmpty() ? null : markup(all));
    }

    private List<InlineKeyboardRow> pickerRows(List<InlineKeyboardButton> buttons) {
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (int i = 0; i < buttons.size(); i += PICKER_ROW) {
            rows.add(new InlineKeyboardRow(buttons.subList(i, Math.min(i + PICKER_ROW, buttons.size()))));
        }
        return rows;
    }

    private static String twoDigits(int value) {
        return value < 10 ? "0" + value : String.valueOf(value);
    }

    private InlineKeyboardMarkup markup(List<InlineKeyboardRow> rows) {
        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }

    private InlineKeyboardButton button(String text, CallbackData data) {
        return InlineKeyboardButton.builder().text(text).callbackData(data.encode()).build();
    }
}
