package org.platform.life_log.service.telegram.mapper;

import java.util.Objects;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.records.PeopleCounts;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

import static org.platform.life_log.service.telegram.mapper.CardKit.BLUE;
import static org.platform.life_log.service.telegram.mapper.CardKit.GREEN;
import static org.platform.life_log.service.telegram.mapper.CardKit.MUTED;
import static org.platform.life_log.service.telegram.mapper.CardKit.PAD;
import static org.platform.life_log.service.telegram.mapper.CardKit.PANEL;
import static org.platform.life_log.service.telegram.mapper.CardKit.PURPLE;
import static org.platform.life_log.service.telegram.mapper.CardKit.RED;
import static org.platform.life_log.service.telegram.mapper.CardKit.TEXT;
import static org.platform.life_log.service.telegram.mapper.CardKit.TRACK;
import static org.platform.life_log.service.telegram.mapper.CardKit.WIDTH;
import static org.platform.life_log.service.telegram.mapper.CardKit.center;
import static org.platform.life_log.service.telegram.mapper.CardKit.drawableName;
import static org.platform.life_log.service.telegram.mapper.CardKit.ellipsis;
import static org.platform.life_log.service.telegram.mapper.CardKit.fitted;
import static org.platform.life_log.service.telegram.mapper.CardKit.fittedCenter;
import static org.platform.life_log.service.telegram.mapper.CardKit.font;
import static org.platform.life_log.service.telegram.mapper.CardKit.graphics;
import static org.platform.life_log.service.telegram.mapper.CardKit.image;
import static org.platform.life_log.service.telegram.mapper.CardKit.initial;
import static org.platform.life_log.service.telegram.mapper.CardKit.plain;
import static org.platform.life_log.service.telegram.mapper.CardKit.png;
import static org.platform.life_log.service.telegram.mapper.CardKit.right;
import static org.platform.life_log.service.telegram.mapper.CardKit.text;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 01:20
 *
 * Admin "Odamlar" bo'limi rasmlari: umumiy (jami, rollar, bugun faol, yangi qo'shilganlar) va bitta odam
 * kartasi (avatar, rol, AI so'rovlari). Rasm faqat xotirada yaratiladi, diskka yozilmaydi.
 */
@Component
@RequiredArgsConstructor
public class PeopleImageRenderer {

    private static final int OVERVIEW_HEIGHT = 250;
    private static final int PANEL_TOP = 72;
    private static final int PANEL_HEIGHT = OVERVIEW_HEIGHT - PANEL_TOP - 20;
    private static final int LEGEND_LEFT = 300;

    private static final int PERSON_HEIGHT = 206;
    private static final int AVATAR = 72;
    private static final int TILES_TOP = 112;
    private static final int TILE_HEIGHT = 76;
    private static final int TILE_GAP = 14;

    private final Msg msg;

    /** Umumiy karta. Shrift yo'q muhitda AWT xato berishi mumkin: chaqiruvchi matnga qaytadi. */
    public byte[] overview(PeopleCounts c) {
        BufferedImage image = image(OVERVIEW_HEIGHT);
        Graphics2D g = graphics(image);
        try {
            text(g, plain(msg.t("admin.people_title")), PAD, 50, font(Font.BOLD, 28), TEXT);
            right(
                    g,
                    msg.t("admin.cards.people_active", Numbers.group(c.activeToday())),
                    WIDTH - PAD,
                    48,
                    font(Font.PLAIN, 22),
                    GREEN);
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Double(PAD, PANEL_TOP, WIDTH - 2.0 * PAD, PANEL_HEIGHT, 28, 28));
            total(g, c);
            roles(g, c);
        } finally {
            g.dispose();
        }
        return png(image);
    }

    /** Bitta odam: today/month AI so'rovlari soni, limit tayyor matn. */
    public byte[] person(
            AppUser u,
            long today,
            long month,
            String limit) {
        BufferedImage image = image(PERSON_HEIGHT);
        Graphics2D g = graphics(image);
        try {
            String name = drawableName(
                    u.getFirstName(),
                    u.getLastName(),
                    u.getUsername(),
                    Objects.toString(u.getTelegramId(), "—"));
            int top = 22;
            g.setColor(roleColor(u.getRole()));
            g.fill(new Ellipse2D.Double(PAD, top, AVATAR, AVATAR));
            center(g, initial(name), PAD + AVATAR / 2, top + 49, font(Font.BOLD, 36), TEXT);
            int x = PAD + AVATAR + 22;
            int room = WIDTH - PAD - x;
            Font big = font(Font.BOLD, 30);
            Font small = font(Font.PLAIN, 20);
            text(g, ellipsis(g, name, big, room), x, top + 33, big, TEXT);
            String role = plain(msg.t("admin.role." + u.getRole().name()));
            String subtitle = u.getUsername() == null ? role : role + " · @" + u.getUsername();
            text(g, ellipsis(g, subtitle, small, room), x, top + 63, small, roleColor(u.getRole()));
            tiles(g, List.of(
                    new String[] {Numbers.group(today), msg.t("admin.cards.requests_today")},
                    new String[] {Numbers.group(month), msg.t("admin.cards.requests_month")},
                    new String[] {limit, msg.t("admin.cards.limit")}));
        } finally {
            g.dispose();
        }
        return png(image);
    }

    private void total(Graphics2D g, PeopleCounts c) {
        int x = PAD + 28;
        text(g, Numbers.group(c.total()), x, PANEL_TOP + 80, font(Font.BOLD, 64), TEXT);
        text(g, msg.t("admin.cards.people_total"), x, PANEL_TOP + 110, font(Font.PLAIN, 20), MUTED);
        fitted(
                g,
                msg.t("admin.cards.people_new", Numbers.group(c.newThisWeek())),
                x,
                PANEL_TOP + 138,
                LEGEND_LEFT - 24 - x,
                Font.BOLD,
                18,
                c.newThisWeek() > 0 ? GREEN : MUTED);
    }

    // Ulushlar chizig'i va ostida rollar ro'yxati (rang, nom, son)
    private void roles(Graphics2D g, PeopleCounts c) {
        int left = LEGEND_LEFT;
        int right = WIDTH - PAD - 28;
        double width = right - left;
        double barTop = PANEL_TOP + 26;
        long[] counts = {c.admins(), c.users(), c.blocked()};
        Role[] roles = {Role.ADMIN, Role.USER, Role.BLOCKED};
        long sum = Math.max(1, c.admins() + c.users() + c.blocked());
        g.setColor(TRACK);
        g.fill(new RoundRectangle2D.Double(left, barTop, width, 14, 14, 14));
        g.setClip(new RoundRectangle2D.Double(left, barTop, width, 14, 14, 14));
        double from = left;
        for (int i = 0; i < roles.length; i++) {
            double part = width * counts[i] / sum;
            g.setColor(roleColor(roles[i]));
            g.fill(new Rectangle2D.Double(from, barTop, part, 14));
            from += part;
        }
        g.setClip(null);
        Font label = font(Font.PLAIN, 20);
        Font value = font(Font.BOLD, 22);
        for (int i = 0; i < roles.length; i++) {
            int y = PANEL_TOP + 72 + i * 30;
            g.setColor(roleColor(roles[i]));
            g.fill(new Ellipse2D.Double(left, y - 13, 14, 14));
            text(g, plain(msg.t("admin.role." + roles[i].name())), left + 26, y, label, TEXT);
            right(g, Numbers.group(counts[i]), right, y, value, TEXT);
        }
    }

    private void tiles(Graphics2D g, List<String[]> items) {
        double width = (WIDTH - 2.0 * PAD - 2 * TILE_GAP) / 3;
        for (int i = 0; i < items.size(); i++) {
            double left = PAD + i * (width + TILE_GAP);
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Double(left, TILES_TOP, width, TILE_HEIGHT, 22, 22));
            int cx = (int) Math.round(left + width / 2);
            fittedCenter(g, items.get(i)[0], cx, TILES_TOP + 38, (int) width - 20, Font.BOLD, 28, TEXT);
            center(g, items.get(i)[1], cx, TILES_TOP + 62, font(Font.PLAIN, 18), MUTED);
        }
    }

    private static Color roleColor(Role role) {
        return switch (role) {
            case ADMIN -> PURPLE;
            case USER -> BLUE;
            case BLOCKED -> RED;
        };
    }
}
