package org.platform.life_log.service.telegram.mapper;

import java.util.Objects;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.telegram.util.ButtonStyle;
import org.platform.life_log.service.telegram.util.CallbackData;
import org.platform.life_log.utils.DateText;
import org.platform.life_log.utils.HtmlText;
import org.platform.life_log.service.contract.PlanService;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

/**
 * Admin "Odamlar" bo'limi: ro'yxat va odam kartasi.
 *
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:40
 */
@Component
@RequiredArgsConstructor
public class PersonCardRenderer {

    public static final String PREFIX = "u";
    public static final String LIST = "l";
    public static final String PAGE = "p";
    public static final String VIEW = "v";
    public static final String ROLE = "r";
    public static final String LIMIT = "lim";
    public static final String NOOP = "np";
    public static final int PAGE_SIZE = 8;

    private static final int MAX_LABEL = 64;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final DateText dates;
    private final Msg msg;
    private final PlanService planService;

    /** Ro'yxat izohi (HTML) va tugmalari; sahifa tugmalari faqat izohni almashtiradi (rasm joyida qoladi). */
    public RenderedCard list(Page<AppUser> page, ZoneId zone) {
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (AppUser u : page.getContent()) {
            String label = msg.t(
                    "admin.people_row",
                    name(u),
                    msg.t("admin.role." + u.getRole().name()),
                    u.getLastSeenAt() == null
                            ? msg.t("profile.none")
                            : dates.shortDay(LocalDate.ofInstant(u.getLastSeenAt(), zone)));
            rows.add(new InlineKeyboardRow(button(
                    label.length() > MAX_LABEL ? label.substring(0, MAX_LABEL - 1) + "…" : label,
                    CallbackData.of(PREFIX, VIEW, u.getId()))));
        }
        int total = Math.max(page.getTotalPages(), 1);
        InlineKeyboardRow nav = new InlineKeyboardRow();
        if (page.hasPrevious()) {
            nav.add(button(msg.t("admin.btn.prev"), CallbackData.of(PREFIX, PAGE, page.getNumber() - 1)));
        }
        nav.add(button((page.getNumber() + 1) + "/" + total, CallbackData.of(PREFIX, NOOP)));
        if (page.hasNext()) {
            nav.add(button(msg.t("admin.btn.next"), CallbackData.of(PREFIX, PAGE, page.getNumber() + 1)));
        }
        rows.add(nav);
        String title = page.isEmpty() ? msg.t("admin.people_empty") : msg.t("admin.people_caption");
        return new RenderedCard(title, markup(rows));
    }

    /** Odam kartasi izohi (HTML): today/month AI so'rovlari soni chaqiruvchidan keladi (rasm bilan bir xil). */
    public RenderedCard card(
            AppUser u,
            UserProfile p,
            long today,
            long month,
            ZoneId zone) {
        String none = msg.t("profile.none");
        String text = msg.t(
                "admin.person_card",
                HtmlText.escape(name(u)),
                u.getUsername() == null ? none : "@" + HtmlText.escape(u.getUsername()),
                Objects.toString(u.getTelegramId(), "—"),
                msg.t("admin.role." + u.getRole().name()),
                date(u.getCreatedAt(), zone),
                date(u.getLastSeenAt(), zone),
                p.getGoal() == null ? none : msg.t("profile.goal." + p.getGoal().name()),
                p.getDailyTargetKcal() == null
                        ? none
                        : msg.t("profile.unit.kcal", Numbers.group(p.getDailyTargetKcal())),
                limit(u),
                Numbers.group(today),
                Numbers.group(month));
        long id = u.getId();
        List<InlineKeyboardRow> rows = List.of(
                new InlineKeyboardRow(
                        button(msg.t("admin.btn.make_user"), role(id, "U")),
                        button(msg.t("admin.btn.make_admin"), role(id, "A"))),
                new InlineKeyboardRow(
                        ButtonStyle.danger(button(msg.t("admin.btn.block"), role(id, "B"))),
                        button(msg.t("admin.btn.limit"), CallbackData.of(PREFIX, LIMIT, id))),
                new InlineKeyboardRow(button(msg.t("admin.btn.back"), CallbackData.of(PREFIX, LIST, 0))));
        return new RenderedCard(text, markup(rows));
    }

    private CallbackData role(long id, String code) {
        return CallbackData.of(
                PREFIX,
                ROLE,
                id,
                code);
    }

    /** Kunlik AI limiti matni (rasm va izoh uchun bir xil): tarif va token limiti. */
    public String limit(AppUser u) {
        if (u.getDailyAiLimit() != null) {
            return msg.t("admin.limit_personal", Numbers.group(u.getDailyAiLimit()));
        }
        String plan = planService.effective(u).getCode();
        String tokens = Numbers.group(planService.dailyTokenLimit(u));
        return u.getPlanExpiresAt() == null || !plan.equals(u.getPlan().getCode())
                ? msg.t("admin.limit_plan", plan, tokens)
                : msg.t("admin.limit_plan_until", plan, tokens, date(u.getPlanExpiresAt(), ZoneId.of(u.getTimezone())));
    }

    private String name(AppUser u) {
        String full = ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                + (u.getLastName() == null ? "" : u.getLastName())).trim();
        if (!full.isEmpty()) {
            return full;
        }
        return u.getUsername() == null ? Objects.toString(u.getTelegramId(), "—") : "@" + u.getUsername();
    }

    // "6 dekabr 2026 yil, 14:30"
    private String date(Instant at, ZoneId zone) {
        if (at == null) {
            return msg.t("profile.none");
        }
        return msg.t("admin.person_date", dates.full(LocalDate.ofInstant(at, zone)), TIME.format(at.atZone(zone)));
    }

    private InlineKeyboardMarkup markup(List<InlineKeyboardRow> rows) {
        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }

    private InlineKeyboardButton button(String text, CallbackData data) {
        return InlineKeyboardButton.builder().text(text).callbackData(data.encode()).build();
    }
}
