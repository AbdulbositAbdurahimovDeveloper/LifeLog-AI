package org.platform.life_log.service.telegram.keyboard;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.records.CatalogPage;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.records.MealRow;
import org.platform.life_log.service.telegram.util.ButtonStyle;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.DateText;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;
import org.platform.life_log.config.properties.AppProp;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.CopyTextButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.api.objects.webapp.WebAppInfo;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 10:40
 */
@Component
@RequiredArgsConstructor
public class Keyboards {

    private static final String HISTORY = "h";
    private static final String WEIGHT = "w";
    private static final String ADMIN = "a";
    private static final int MAX_LABEL = 64;
    private static final int MAX_MODEL_LABEL = 60;
    private static final List<String> MENU_KEYS = List.of(
            "menu.today", "menu.history", "menu.weight", "menu.profile", "menu.mobile", "menu.admin",
            "admin.menu.provider", "admin.menu.model", "admin.menu.people", "admin.menu.stats", "admin.menu.limits",
            "admin.menu.back");

    private final Msg msg;
    private final DateText dates;
    private final AppProp appProp;

    public ReplyKeyboardMarkup mainMenu(AppUser u) {
        List<KeyboardRow> rows = new ArrayList<>(List.of(
                row("menu.today", "menu.history"),
                row("menu.weight", "menu.profile"),
                row("menu.mobile")));
        if (u.getRole() == Role.ADMIN) {
            rows.add(row("menu.admin"));
        }
        return markup(rows);
    }

    // /start: Mini App (Telegram ichida) va tashqi brauzerda sayt
    public InlineKeyboardMarkup openApp() {
        String url = appProp.getWeb().getAppUrl();
        return InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(InlineKeyboardButton.builder()
                        .text(msg.t("start.btn.app")).webApp(new WebAppInfo(url)).build()))
                .keyboardRow(new InlineKeyboardRow(InlineKeyboardButton.builder()
                        .text(msg.t("start.btn.browser")).url(url).build()))
                .build();
    }

    public InlineKeyboardMarkup copyCode(String code) {
        return InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(InlineKeyboardButton.builder()
                        .text(msg.t("tglogin.btn.copy"))
                        .copyText(CopyTextButton.builder().text(code).build())
                        .build()))
                .build();
    }

    public InlineKeyboardMarkup mobilePlatforms() {
        return InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(
                        button(msg.t("mobile.btn.android"), CallbackData.of("app", "android")),
                        button(msg.t("mobile.btn.ios"), CallbackData.of("app", "ios"))))
                .build();
    }

    public InlineKeyboardMarkup mobileAndroid() {
        return InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(ButtonStyle.primary(
                        button(msg.t("mobile.btn.apk"), CallbackData.of("app", "apk")))))
                .keyboardRow(new InlineKeyboardRow(InlineKeyboardButton.builder()
                        .text(msg.t("mobile.btn.web")).url(appProp.getWeb().getAppUrl()).build()))
                .build();
    }

    public ReplyKeyboardMarkup adminMenu() {
        return markup(List.of(
                row("admin.menu.provider", "admin.menu.model"),
                row("admin.menu.people", "admin.menu.stats"),
                row("admin.menu.limits"),
                row("admin.menu.back")));
    }

    /** previous/next: o'tiladigan kun (ma'lumoti bor); bo'sh bo'lsa tegishli tugma chiqmaydi. */
    public InlineKeyboardMarkup history(
            DaySummary day,
            Optional<LocalDate> previous,
            Optional<LocalDate> next) {
        List<InlineKeyboardRow> rows = new ArrayList<>(day.meals().stream()
                .map(m -> new InlineKeyboardRow(button(mealLabel(m), CallbackData.of(HISTORY, "v", m.mealId()))))
                .toList());
        InlineKeyboardRow nav = new InlineKeyboardRow();
        previous.ifPresent(d -> nav.add(button(
                msg.t("history.prev", dates.shortDay(d)),
                CallbackData.of(HISTORY, "d", d.toEpochDay()))));
        next.ifPresent(d -> nav.add(button(
                msg.t("history.next", dates.shortDay(d)),
                CallbackData.of(HISTORY, "d", d.toEpochDay()))));
        if (!nav.isEmpty()) {
            rows.add(nav);
        }
        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }

    public InlineKeyboardMarkup weightPrompt() {
        return InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(
                        ButtonStyle.primary(button(msg.t("weight.btn_new"), CallbackData.of(WEIGHT, "n")))))
                .build();
    }

    /**
     * Tarixda ochilgan ovqat: xabarning o'zini yoki ovqatni tarixdan o'chirish. listId: kun kartasi xabari, ovqat
     * o'chirilgach yangilanadi.
     */
    public InlineKeyboardMarkup historyMeal(long mealId, long listId) {
        return InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(button(msg.t("history.close"), CallbackData.of(HISTORY, "x"))))
                .keyboardRow(new InlineKeyboardRow(ButtonStyle.danger(
                        button(msg.t("history.delete"), CallbackData.of(HISTORY, "a", mealId, listId)))))
                .build();
    }

    public InlineKeyboardMarkup historyMealDelete(long mealId, long listId) {
        return InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(ButtonStyle.danger(
                        button(msg.t("history.delete_yes"), CallbackData.of(HISTORY, "r", mealId, listId)))))
                .keyboardRow(new InlineKeyboardRow(
                        button(msg.t("history.delete_no"), CallbackData.of(HISTORY, "k", mealId, listId))))
                .build();
    }

    /** Faqat xabar o'chadi, ovqat va kun hisobi o'zgarmaydi. */
    public InlineKeyboardMarkup closeMessage() {
        return InlineKeyboardMarkup.builder()
                .keyboardRow(new InlineKeyboardRow(button(msg.t("history.close"), CallbackData.of(HISTORY, "x"))))
                .build();
    }

    public InlineKeyboardMarkup providers(Set<AiProvider> providers) {
        return InlineKeyboardMarkup.builder()
                .keyboard(providers.stream()
                        .map(p -> new InlineKeyboardRow(button(
                                msg.t("admin.provider." + p.name()),
                                CallbackData.of(ADMIN, "pp", p.name()))))
                        .toList())
                .build();
    }

    public InlineKeyboardMarkup catalog(CatalogPage p) {
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (int i = 0; i < p.ids().size(); i++) {
            String id = p.ids().get(i);
            String label = id.length() > MAX_MODEL_LABEL ? id.substring(0, MAX_MODEL_LABEL) : id;
            rows.add(new InlineKeyboardRow(button(
                    label,
                    CallbackData.of(ADMIN, "ms", p.firstIndex() + i, p.listId()))));
        }
        InlineKeyboardRow nav = new InlineKeyboardRow();
        if (p.page() > 0) {
            nav.add(button(msg.t("admin.btn.prev"), CallbackData.of(ADMIN, "mp", p.page() - 1, p.listId())));
        }
        nav.add(button((p.page() + 1) + "/" + p.totalPages(), CallbackData.of(ADMIN, "np")));
        if (p.page() < p.totalPages() - 1) {
            nav.add(button(msg.t("admin.btn.next"), CallbackData.of(ADMIN, "mp", p.page() + 1, p.listId())));
        }
        rows.add(nav);
        rows.add(new InlineKeyboardRow(button(msg.t("admin.btn.search"), CallbackData.of(ADMIN, "mq", p.listId()))));
        // Provayderlar ro'yxatiga qaytish (umumiy rasm shu xabarning o'zida qaytadi)
        rows.add(new InlineKeyboardRow(button(msg.t("admin.btn.back"), CallbackData.of(ADMIN, "pv"))));
        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }

    /**
     * Faqat keyingi qadam tugmasi: sinalmagan nomzodda "Sinash", sinovdan o'tganida "Tasdiqlash" (sinov paytida
     * hech biri, rasm yuborish kutiladi). Pastda doim boshqa model tanlash, nomzod bo'lsa uni bekor qilish.
     */
    public InlineKeyboardMarkup modelStatus(
            boolean hasCandidate,
            boolean hasActive,
            boolean testMode,
            boolean testOk) {
        List<InlineKeyboardRow> rows = new ArrayList<>();
        if (hasCandidate && testOk) {
            rows.add(new InlineKeyboardRow(
                    ButtonStyle.success(button(msg.t("admin.btn.activate"), CallbackData.of(ADMIN, "ma")))));
        } else if (hasCandidate && !testMode) {
            rows.add(new InlineKeyboardRow(
                    ButtonStyle.primary(button(msg.t("admin.btn.test"), CallbackData.of(ADMIN, "mt")))));
        }
        // Hech narsa tanlanmagan bo'lsa yagona qadam "Model tanlash": u ko'k
        InlineKeyboardButton pick = hasCandidate || hasActive
                ? button(msg.t("admin.btn.change"), CallbackData.of(ADMIN, "pv"))
                : ButtonStyle.primary(button(msg.t("admin.btn.pick"), CallbackData.of(ADMIN, "pv")));
        InlineKeyboardRow bottom = new InlineKeyboardRow(pick);
        if (hasCandidate) {
            bottom.add(ButtonStyle.danger(button(msg.t("admin.btn.cancel"), CallbackData.of(ADMIN, "mc"))));
        }
        rows.add(bottom);
        return InlineKeyboardMarkup.builder().keyboard(rows).build();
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
