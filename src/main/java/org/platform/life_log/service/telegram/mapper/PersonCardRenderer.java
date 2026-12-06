package org.platform.life_log.service.telegram.mapper;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.records.UsageSummary;
import org.platform.life_log.payload.telegram.RenderedCard;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.service.contract.StatsService;
import org.platform.life_log.service.telegram.util.CallbackData;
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
    public static final String VIEW = "v";
    public static final String ROLE = "r";
    public static final String LIMIT = "lim";
    public static final String NOOP = "np";
    public static final int PAGE_SIZE = 8;

    private static final int MAX_LABEL = 64;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM");
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final ProfileService profileService;
    private final StatsService statsService;
    private final Clock clock;
    private final Msg msg;

    public RenderedCard list(Page<AppUser> page, ZoneId zone) {
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (AppUser u : page.getContent()) {
            String label = msg.t(
                    "admin.people_row",
                    name(u),
                    msg.t("admin.role." + u.getRole().name()),
                    date(u.getLastSeenAt(), DAY, zone));
            rows.add(new InlineKeyboardRow(button(
                    label.length() > MAX_LABEL ? label.substring(0, MAX_LABEL - 1) + "…" : label,
                    CallbackData.of(PREFIX, VIEW, u.getId()))));
        }
        int total = Math.max(page.getTotalPages(), 1);
        InlineKeyboardRow nav = new InlineKeyboardRow();
        if (page.hasPrevious()) {
            nav.add(button(msg.t("admin.btn.prev"), CallbackData.of(PREFIX, LIST, page.getNumber() - 1)));
        }
        nav.add(button((page.getNumber() + 1) + "/" + total, CallbackData.of(PREFIX, NOOP)));
        if (page.hasNext()) {
            nav.add(button(msg.t("admin.btn.next"), CallbackData.of(PREFIX, LIST, page.getNumber() + 1)));
        }
        rows.add(nav);
        String title = page.isEmpty() ? msg.t("admin.people_empty") : msg.t("admin.people_title");
        return new RenderedCard(title, markup(rows));
    }

    public RenderedCard card(AppUser u, ZoneId zone) {
        UserProfile p = profileService.getOrCreate(u);
        String none = msg.t("profile.none");
        LocalDate today = LocalDate.now(clock.withZone(zone));
        String text = msg.t(
                "admin.person_card",
                name(u),
                u.getUsername() == null ? none : "@" + u.getUsername(),
                String.valueOf(u.getTelegramId()),
                msg.t("admin.role." + u.getRole().name()),
                date(u.getCreatedAt(), DAY_TIME, zone),
                date(u.getLastSeenAt(), DAY_TIME, zone),
                p.getGoal() == null ? none : msg.t("profile.goal." + p.getGoal().name()),
                p.getDailyTargetKcal() == null
                        ? none
                        : msg.t("profile.unit.kcal", Numbers.group(p.getDailyTargetKcal())),
                u.getDailyAiLimit() == null
                        ? msg.t("admin.limit_default")
                        : msg.t("admin.limit_value", String.valueOf(u.getDailyAiLimit())),
                requests(u, today, today, zone),
                requests(u, today.withDayOfMonth(1), today, zone));
        long id = u.getId();
        List<InlineKeyboardRow> rows = List.of(
                new InlineKeyboardRow(
                        button(msg.t("admin.btn.make_user"), role(id, "U")),
                        button(msg.t("admin.btn.make_admin"), role(id, "A"))),
                new InlineKeyboardRow(
                        button(msg.t("admin.btn.block"), role(id, "B")),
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

    private String requests(
            AppUser u,
            LocalDate from,
            LocalDate to,
            ZoneId zone) {
        UsageSummary usage = statsService.forUser(
                u.getId(),
                from,
                to,
                zone);
        return Numbers.group(usage.requests());
    }

    private String name(AppUser u) {
        String full = ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                + (u.getLastName() == null ? "" : u.getLastName())).trim();
        if (!full.isEmpty()) {
            return full;
        }
        return u.getUsername() == null ? String.valueOf(u.getTelegramId()) : "@" + u.getUsername();
    }

    private String date(Instant at, DateTimeFormatter format, ZoneId zone) {
        return at == null ? msg.t("profile.none") : format.format(at.atZone(zone));
    }

    private InlineKeyboardMarkup markup(List<InlineKeyboardRow> rows) {
        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }

    private InlineKeyboardButton button(String text, CallbackData data) {
        return InlineKeyboardButton.builder().text(text).callbackData(data.encode()).build();
    }
}
