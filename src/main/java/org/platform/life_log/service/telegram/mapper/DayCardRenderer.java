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

    private final Msg msg;

    /** PNG baytlari. Shrift yo'q muhitda AWT xato berishi mumkin: chaqiruvchi matnga qaytadi. */
    public byte[] render(DaySummary s, boolean today) {
        int height = 70 + 240 + 3 * 54 + 24;
        BufferedImage image = image(height);
        Graphics2D g = graphics(image);
        try {
            int y = header(g, s, today);
            y = ring(g, s, y);
            macros(g, s.totals(), y);
        } finally {
            g.dispose();
        }
        return png(image);
    }

    private int header(Graphics2D g, DaySummary s, boolean today) {
        String title = plain(today ? msg.t("report.today_title") : msg.t("report.day_title", s.date().format(DATE)));
        text(g, title, PAD, 56, font(Font.BOLD, 30), TEXT);
        if (today) {
            String date = s.date().format(DATE);
            right(g, date, WIDTH - PAD, 54, font(Font.PLAIN, 24), MUTED);
        }
        return 70;
    }

    private int ring(Graphics2D g, DaySummary s, int top) {
        g.setColor(PANEL);
        g.fill(new RoundRectangle2D.Double(PAD, top, WIDTH - 2.0 * PAD, 220, 28, 28));
        int size = 170;
        int cx = PAD + 24 + size / 2;
        int cy = top + 110;
        double ratio = s.target().isEmpty() ? 0 : (double) s.totals().kcal() / s.target().getAsInt();
        g.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(TRACK);
        g.draw(new Arc2D.Double(cx - size / 2.0, cy - size / 2.0, size, size, 0, 360, Arc2D.OPEN));
        g.setColor(color(s));
        g.draw(new Arc2D.Double(cx - size / 2.0, cy - size / 2.0, size, size, 90, -360 * Math.min(1.0, ratio),
                Arc2D.OPEN));
        center(g, Numbers.group(s.totals().kcal()), cx, cy + 4, font(Font.BOLD, 40), TEXT);
        String unit = s.target().isEmpty()
                ? msg.t("card.eaten")
                : msg.t("card.of_target", Numbers.group(s.target().getAsInt()));
        center(g, unit, cx, cy + 36, font(Font.PLAIN, 20), MUTED);
        int tx = cx + size / 2 + 40;
        if (s.target().isEmpty()) {
            text(g, plain(msg.t("report.total", Numbers.group(s.totals().kcal()))), tx, cy, font(Font.BOLD, 28), TEXT);
        } else {
            long percent = Math.round(ratio * 100);
            text(g, percent + "%", tx, cy - 8, font(Font.BOLD, 54), color(s));
            text(g, plain(statusText(s)), tx, cy + 28, font(Font.BOLD, 24), color(s));
            text(g, plain(msg.t("profile.goal." + goal(s).name())), tx, cy + 58, font(Font.PLAIN, 20), MUTED);
        }
        return top + 220 + 20;
    }

    private int macros(Graphics2D g, MealTotals t, int top) {
        double sum = Math.max(1, t.protein() * 4.0 + t.carbs() * 4.0 + t.fat() * 9.0);
        int y = top;
        y = macro(g, msg.t("card.protein"), t.protein(), t.protein() * 4.0 / sum, BLUE, y);
        y = macro(g, msg.t("card.fat"), t.fat(), t.fat() * 9.0 / sum, ORANGE, y);
        return macro(g, msg.t("card.carbs"), t.carbs(), t.carbs() * 4.0 / sum, PURPLE, y);
    }

    private int macro(Graphics2D g, String name, int grams, double share, Color color, int top) {
        text(g, name, PAD, top + 22, font(Font.PLAIN, 24), TEXT);
        String value = msg.t("card.grams", String.valueOf(grams));
        right(g, value, WIDTH - PAD, top + 22, font(Font.BOLD, 24), TEXT);
        double barWidth = WIDTH - 2.0 * PAD;
        g.setColor(TRACK);
        g.fill(new RoundRectangle2D.Double(PAD, top + 32, barWidth, 12, 12, 12));
        g.setColor(color);
        g.fill(new RoundRectangle2D.Double(PAD, top + 32, Math.max(12, barWidth * share), 12, 12, 12));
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
