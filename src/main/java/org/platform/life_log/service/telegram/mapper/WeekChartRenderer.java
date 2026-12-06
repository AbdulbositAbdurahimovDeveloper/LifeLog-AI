package org.platform.life_log.service.telegram.mapper;

import static org.platform.life_log.service.telegram.mapper.CardKit.BG;
import static org.platform.life_log.service.telegram.mapper.CardKit.BLUE;
import static org.platform.life_log.service.telegram.mapper.CardKit.GREEN;
import static org.platform.life_log.service.telegram.mapper.CardKit.MUTED;
import static org.platform.life_log.service.telegram.mapper.CardKit.ORANGE;
import static org.platform.life_log.service.telegram.mapper.CardKit.PAD;
import static org.platform.life_log.service.telegram.mapper.CardKit.PANEL;
import static org.platform.life_log.service.telegram.mapper.CardKit.RED;
import static org.platform.life_log.service.telegram.mapper.CardKit.TEXT;
import static org.platform.life_log.service.telegram.mapper.CardKit.TRACK;
import static org.platform.life_log.service.telegram.mapper.CardKit.WIDTH;
import static org.platform.life_log.service.telegram.mapper.CardKit.center;
import static org.platform.life_log.service.telegram.mapper.CardKit.fittedCenter;
import static org.platform.life_log.service.telegram.mapper.CardKit.font;
import static org.platform.life_log.service.telegram.mapper.CardKit.graphics;
import static org.platform.life_log.service.telegram.mapper.CardKit.image;
import static org.platform.life_log.service.telegram.mapper.CardKit.plain;
import static org.platform.life_log.service.telegram.mapper.CardKit.png;
import static org.platform.life_log.service.telegram.mapper.CardKit.right;
import static org.platform.life_log.service.telegram.mapper.CardKit.text;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.records.DaySummary;
import org.platform.life_log.utils.DateText;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/10/26 16:20
 *
 * Oxirgi 7 kunni ustunli grafik qilib chizadi (maqsad chizig'i bilan). Faqat xotirada.
 */
@Component
@RequiredArgsConstructor
public class WeekChartRenderer {

    private static final int HEIGHT = 300;
    private static final int PLOT_TOP = 118;
    private static final int PLOT_BOTTOM = 238;

    private final Msg msg;
    private final DateText dates;

    public byte[] render(List<DaySummary> days) {
        BufferedImage image = image(HEIGHT);
        Graphics2D g = graphics(image);
        try {
            text(g, plain(msg.t("report.week_title")), PAD, 46, font(Font.BOLD, 28), TEXT);
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Double(PAD, 64, WIDTH - 2.0 * PAD, HEIGHT - 64 - 20, 28, 28));
            int target = days.stream()
                    .filter(d -> d.target().isPresent())
                    .mapToInt(d -> d.target().getAsInt())
                    .max()
                    .orElse(0);
            int peak = days.stream().mapToInt(d -> d.totals().kcal()).max().orElse(0);
            double scale = Math.max(1, Math.max(peak, target) * 1.12);
            bars(g, days, scale, target);
            average(g, days);
        } finally {
            g.dispose();
        }
        return png(image);
    }

    // Avval fon ustunlari, keyin maqsad chizig'i, oxirida rangli ustunlar: chiziq ustun ichidagi sonni kesmaydi
    private void bars(Graphics2D g, List<DaySummary> days, double scale, int target) {
        int inner = WIDTH - 2 * PAD - 40;
        int slot = inner / days.size();
        int barWidth = slot - 22;
        for (int i = 0; i < days.size(); i++) {
            int x = PAD + 20 + i * slot + 11;
            g.setColor(TRACK);
            g.fill(new RoundRectangle2D.Double(x, PLOT_TOP, barWidth, PLOT_BOTTOM - PLOT_TOP, 10, 10));
        }
        if (target > 0) {
            targetLine(g, target, scale);
        }
        for (int i = 0; i < days.size(); i++) {
            DaySummary d = days.get(i);
            int x = PAD + 20 + i * slot + 11;
            int kcal = d.totals().kcal();
            double h = (PLOT_BOTTOM - PLOT_TOP) * kcal / scale;
            if (kcal > 0) {
                g.setColor(color(kcal, d));
                g.fill(new RoundRectangle2D.Double(x, PLOT_BOTTOM - h, barWidth, h, 10, 10));
                // Yetarli joy bo'lsa son ustun ichida, aks holda ustida
                boolean inside = h >= 40;
                center(g, Numbers.group(kcal), x + barWidth / 2,
                        (int) (PLOT_BOTTOM - h) + (inside ? 24 : -8),
                        font(Font.BOLD, 15), inside ? BG : TEXT);
            } else {
                center(g, "—", x + barWidth / 2, PLOT_BOTTOM - 10, font(Font.PLAIN, 18), MUTED);
            }
            fittedCenter(
                    g,
                    dates.shortDay(d.date()),
                    x + barWidth / 2,
                    PLOT_BOTTOM + 24,
                    slot - 4,
                    Font.PLAIN,
                    16,
                    MUTED);
        }
    }

    // Maqsadgacha yashil, oshsa to'q sariq/qizil; maqsad yo'q bo'lsa ko'k
    private Color color(int kcal, DaySummary d) {
        if (d.target().isEmpty()) {
            return BLUE;
        }
        int over = kcal - d.target().getAsInt();
        if (over <= 0) {
            return GREEN;
        }
        return over > d.target().getAsInt() * 0.1 ? RED : ORANGE;
    }

    private void targetLine(Graphics2D g, int target, double scale) {
        int y = (int) (PLOT_BOTTOM - (PLOT_BOTTOM - PLOT_TOP) * target / scale);
        g.setColor(MUTED);
        g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10,
                new float[] {10, 8}, 0));
        g.drawLine(PAD + 14, y, WIDTH - PAD - 14, y);
        g.setStroke(new BasicStroke(1));
        right(g, msg.t("chart.target", Numbers.group(target)), WIDTH - PAD - 24, 96, font(Font.PLAIN, 20), MUTED);
    }

    private void average(Graphics2D g, List<DaySummary> days) {
        int avg = (int) Math.round(days.stream()
                .filter(d -> !d.meals().isEmpty())
                .mapToInt(d -> d.totals().kcal())
                .average()
                .orElse(0));
        text(g, plain(msg.t("report.week_avg", Numbers.group(avg))), PAD + 20, 96, font(Font.BOLD, 24), TEXT);
    }
}
