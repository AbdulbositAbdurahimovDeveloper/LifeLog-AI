package org.platform.life_log.service.telegram.mapper;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.Goal;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.payload.records.MealRow;
import org.platform.life_log.payload.records.MealTotals;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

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

    private static final int WIDTH = 760;
    private static final int PAD = 36;
    private static final int MAX_MEALS = 8;
    private static final int MAX_TITLE_CHARS = 30;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final Color BG = new Color(0x17, 0x1B, 0x26);
    private static final Color PANEL = new Color(0x22, 0x28, 0x38);
    private static final Color TEXT = new Color(0xF2, 0xF4, 0xF8);
    private static final Color MUTED = new Color(0x93, 0x9C, 0xB0);
    private static final Color TRACK = new Color(0x34, 0x3C, 0x50);
    private static final Color GREEN = new Color(0x34, 0xC7, 0x59);
    private static final Color ORANGE = new Color(0xFF, 0x95, 0x00);
    private static final Color RED = new Color(0xFF, 0x3B, 0x30);
    private static final Color BLUE = new Color(0x0A, 0x84, 0xFF);
    private static final Color PURPLE = new Color(0xBF, 0x5A, 0xF2);

    private final Msg msg;

    /** PNG baytlari. Shrift yo'q muhitda AWT xato berishi mumkin: chaqiruvchi matnga qaytadi. */
    public byte[] render(DaySummary s, boolean today) {
        int shown = Math.min(s.meals().size(), MAX_MEALS);
        int height = 70 + 250 + 3 * 54 + 30 + (shown > 0 ? 20 + shown * 46 + (s.meals().size() > shown ? 34 : 0) : 0)
                + PAD;
        BufferedImage image = new BufferedImage(WIDTH, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setColor(BG);
            g.fillRect(0, 0, WIDTH, height);
            int y = header(g, s, today);
            y = ring(g, s, y);
            y = macros(g, s.totals(), y);
            meals(g, s, shown, y);
        } finally {
            g.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(48 * 1024);
        try {
            ImageIO.write(image, "png", out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    private int header(Graphics2D g, DaySummary s, boolean today) {
        String title = plain(today ? msg.t("report.today_title") : msg.t("report.day_title", s.date().format(DATE)));
        text(g, title, PAD, 56, font(Font.BOLD, 30), TEXT);
        if (today) {
            String date = s.date().format(DATE);
            FontMetrics fm = g.getFontMetrics(font(Font.PLAIN, 24));
            text(g, date, WIDTH - PAD - fm.stringWidth(date), 54, font(Font.PLAIN, 24), MUTED);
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
            Goal goal = goal(s);
            text(g, plain(statusText(s)), tx, cy - 6, font(Font.BOLD, 30), color(s));
            text(g, plain(msg.t("profile.goal." + goal.name())), tx, cy + 34, font(Font.PLAIN, 22), MUTED);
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
        FontMetrics fm = g.getFontMetrics(font(Font.BOLD, 24));
        text(g, value, WIDTH - PAD - fm.stringWidth(value), top + 22, font(Font.BOLD, 24), TEXT);
        double barWidth = WIDTH - 2.0 * PAD;
        g.setColor(TRACK);
        g.fill(new RoundRectangle2D.Double(PAD, top + 32, barWidth, 12, 12, 12));
        g.setColor(color);
        g.fill(new RoundRectangle2D.Double(PAD, top + 32, Math.max(12, barWidth * share), 12, 12, 12));
        return top + 54;
    }

    private void meals(Graphics2D g, DaySummary s, int shown, int top) {
        if (shown == 0) {
            return;
        }
        int y = top + 20;
        for (MealRow m : s.meals().subList(0, shown)) {
            g.setColor(TRACK);
            g.fillRect(PAD, y, WIDTH - 2 * PAD, 2);
            String title = m.title().length() > MAX_TITLE_CHARS
                    ? m.title().substring(0, MAX_TITLE_CHARS) + "…"
                    : m.title();
            text(g, plain(msg.t("meal.type." + m.type().name())), PAD, y + 32, font(Font.PLAIN, 20), MUTED);
            text(g, title, PAD + 150, y + 32, font(Font.PLAIN, 22), TEXT);
            String kcal = Numbers.group(m.kcal());
            FontMetrics fm = g.getFontMetrics(font(Font.BOLD, 22));
            text(g, kcal, WIDTH - PAD - fm.stringWidth(kcal), y + 32, font(Font.BOLD, 22), TEXT);
            y += 46;
        }
        if (s.meals().size() > shown) {
            text(g, msg.t("card.more", String.valueOf(s.meals().size() - shown)), PAD, y + 26, font(Font.PLAIN, 20),
                    MUTED);
        }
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

    private static Font font(int style, int size) {
        return new Font(Font.SANS_SERIF, style, size);
    }

    private static void text(Graphics2D g, String value, int x, int y, Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        g.drawString(value, x, y);
    }

    private static void center(Graphics2D g, String value, int cx, int y, Font font, Color color) {
        FontMetrics fm = g.getFontMetrics(font);
        text(g, value, cx - fm.stringWidth(value) / 2, y, font, color);
    }

    // AWT standart shriftlarida emoji yo'q: matn boshidagi emoji/belgilar olib tashlanadi
    private static String plain(String raw) {
        return raw.replaceFirst("^[^\\p{L}\\p{N}]+", "");
    }
}
