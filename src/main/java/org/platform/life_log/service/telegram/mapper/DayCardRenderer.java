package org.platform.life_log.service.telegram.mapper;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.records.MealTotals;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

import static org.platform.life_log.service.telegram.mapper.CardKit.BG;
import static org.platform.life_log.service.telegram.mapper.CardKit.BLUE;
import static org.platform.life_log.service.telegram.mapper.CardKit.center;
import static org.platform.life_log.service.telegram.mapper.CardKit.fitted;
import static org.platform.life_log.service.telegram.mapper.CardKit.font;
import static org.platform.life_log.service.telegram.mapper.CardKit.graphics;
import static org.platform.life_log.service.telegram.mapper.CardKit.GREEN;
import static org.platform.life_log.service.telegram.mapper.CardKit.image;
import static org.platform.life_log.service.telegram.mapper.CardKit.MUTED;
import static org.platform.life_log.service.telegram.mapper.CardKit.ORANGE;
import static org.platform.life_log.service.telegram.mapper.CardKit.PAD;
import static org.platform.life_log.service.telegram.mapper.CardKit.PANEL;
import static org.platform.life_log.service.telegram.mapper.CardKit.plain;
import static org.platform.life_log.service.telegram.mapper.CardKit.png;
import static org.platform.life_log.service.telegram.mapper.CardKit.PURPLE;
import static org.platform.life_log.service.telegram.mapper.CardKit.RED;
import static org.platform.life_log.service.telegram.mapper.CardKit.right;
import static org.platform.life_log.service.telegram.mapper.CardKit.TEXT;
import static org.platform.life_log.service.telegram.mapper.CardKit.text;
import static org.platform.life_log.service.telegram.mapper.CardKit.TRACK;
import static org.platform.life_log.service.telegram.mapper.CardKit.WIDTH;

/**
 * Created by: Abdulbosit
 * DateTime: 12/10/26 15:00
 *
 * Kunlik hisobotni PNG karta qilib chizadi. Rasm faqat xotirada yaratiladi va to'g'ridan-to'g'ri
 * Telegram'ga yuboriladi: diskka ham, S3'ga ham yozilmaydi.
 */
@Component
@RequiredArgsConstructor
public class DayCardRenderer {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final int HEIGHT = 280;
    private static final int PANEL_TOP = 68;
    private static final int PANEL_HEIGHT = HEIGHT - PANEL_TOP - 20;
    private static final int MACROS_LEFT = 520;

    private final Msg msg;

    /** PNG baytlari. Shrift yo'q muhitda AWT xato berishi mumkin: chaqiruvchi matnga qaytadi. */
    public byte[] render(DaySummary s, boolean today) {
        BufferedImage image = image(HEIGHT);
        Graphics2D g = graphics(image);
        try {
            header(g, s, today);
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Double(PAD, PANEL_TOP, WIDTH - 2.0 * PAD, PANEL_HEIGHT, 28, 28));
            ring(g, s);
            macros(g, s.totals());
        } finally {
            g.dispose();
        }
        return png(image);
    }

    private void header(Graphics2D g, DaySummary s, boolean today) {
        String title = plain(today ? msg.t("report.today_title") : msg.t("report.day_title", s.date().format(DATE)));
        text(g, title, PAD, 50, font(Font.BOLD, 28), TEXT);
        if (today) {
            right(g, s.date().format(DATE), WIDTH - PAD, 48, font(Font.PLAIN, 22), MUTED);
        }
    }

    private void ring(Graphics2D g, DaySummary s) {
        int size = 130;
        int cx = PAD + 24 + size / 2;
        int cy = PANEL_TOP + PANEL_HEIGHT / 2;
        double ratio = s.target().isEmpty() ? 0 : (double) s.totals().kcal() / s.target().getAsInt();
        g.setStroke(new BasicStroke(16, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(TRACK);
        g.draw(new Arc2D.Double(cx - size / 2.0, cy - size / 2.0, size, size, 0, 360, Arc2D.OPEN));
        g.setColor(color(s));
        g.draw(new Arc2D.Double(
                cx - size / 2.0,
                cy - size / 2.0,
                size,
                size,
                90,
                -360 * Math.min(1.0, ratio),
                Arc2D.OPEN));
        center(g, Numbers.group(s.totals().kcal()), cx, cy + 2, font(Font.BOLD, 34), TEXT);
        String unit = s.target().isEmpty()
                ? msg.t("card.eaten")
                : msg.t("card.of_target", Numbers.group(s.target().getAsInt()));
        center(g, unit, cx, cy + 28, font(Font.PLAIN, 17), MUTED);
        int tx = cx + size / 2 + 36;
        if (s.target().isEmpty()) {
            String total = plain(msg.t("report.total", Numbers.group(s.totals().kcal())));
            text(g, total, tx, cy + 8, font(Font.BOLD, 26), TEXT);
            return;
        }
        text(g, Math.round(ratio * 100) + "%", tx, cy - 6, font(Font.BOLD, 50), color(s));
        fitted(g, plain(statusText(s)), tx, cy + 30, MACROS_LEFT - 20 - tx, Font.BOLD, 22, color(s));
        text(g, plain(msg.t("profile.goal." + goal(s).name())), tx, cy + 56, font(Font.PLAIN, 19), MUTED);
    }

    private void macros(Graphics2D g, MealTotals t) {
        double sum = Math.max(1, t.protein() * 4.0 + t.carbs() * 4.0 + t.fat() * 9.0);
        int left = MACROS_LEFT;
        int y = PANEL_TOP + 22;
        y = macro(g, msg.t("card.protein"), t.protein(), t.protein() * 4.0 / sum, BLUE, left, y);
        y = macro(g, msg.t("card.fat"), t.fat(), t.fat() * 9.0 / sum, ORANGE, left, y);
        macro(g, msg.t("card.carbs"), t.carbs(), t.carbs() * 4.0 / sum, PURPLE, left, y);
    }

    private int macro(
            Graphics2D g,
            String name,
            int grams,
            double share,
            Color color,
            int left,
            int top) {
        int right = WIDTH - PAD - 28;
        text(g, name, left, top + 20, font(Font.PLAIN, 20), TEXT);
        right(g, msg.t("card.grams", String.valueOf(grams)), right, top + 20, font(Font.BOLD, 20), TEXT);
        double barWidth = right - left;
        g.setColor(TRACK);
        g.fill(new RoundRectangle2D.Double(left, top + 30, barWidth, 10, 10, 10));
        g.setColor(color);
        g.fill(new RoundRectangle2D.Double(left, top + 30, Math.max(10, barWidth * share), 10, 10, 10));
        return top + 54;
    }

    private String statusText(DaySummary s) {
        int diff = s.totals().kcal() - s.target().getAsInt();
        String amount = Numbers.group(Math.abs(diff));
        if (goal(s) == Goal.GAIN) {
            return msg.t(diff < 0 ? "report.missing" : "report.reached", amount);
        }
        return msg.t(diff <= 0 ? "report.remaining" : "report.over", amount);
    }

    // Ozish/saqlashda oshib ketish xavfli; ortishda esa yetishmaslik
    private Color color(DaySummary s) {
        if (s.target().isEmpty()) {
            return BLUE;
        }
        int diff = s.totals().kcal() - s.target().getAsInt();
        if (goal(s) == Goal.GAIN) {
            return diff >= 0 ? GREEN : ORANGE;
        }
        if (diff <= 0) {
            return GREEN;
        }
        return diff > s.target().getAsInt() * 0.1 ? RED : ORANGE;
    }

    private Goal goal(DaySummary s) {
        return s.goal() == null ? Goal.MAINTAIN : s.goal();
    }

}
