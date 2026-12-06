package org.platform.life_log.service.telegram.mapper;

import static org.platform.life_log.service.telegram.mapper.CardKit.BLUE;
import static org.platform.life_log.service.telegram.mapper.CardKit.MUTED;
import static org.platform.life_log.service.telegram.mapper.CardKit.PAD;
import static org.platform.life_log.service.telegram.mapper.CardKit.PANEL;
import static org.platform.life_log.service.telegram.mapper.CardKit.TEXT;
import static org.platform.life_log.service.telegram.mapper.CardKit.TRACK;
import static org.platform.life_log.service.telegram.mapper.CardKit.WIDTH;
import static org.platform.life_log.service.telegram.mapper.CardKit.font;
import static org.platform.life_log.service.telegram.mapper.CardKit.graphics;
import static org.platform.life_log.service.telegram.mapper.CardKit.image;
import static org.platform.life_log.service.telegram.mapper.CardKit.plain;
import static org.platform.life_log.service.telegram.mapper.CardKit.png;
import static org.platform.life_log.service.telegram.mapper.CardKit.right;
import static org.platform.life_log.service.telegram.mapper.CardKit.text;

import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.records.WeightPoint;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/10/26 16:30
 *
 * Vazn o'zgarishini chiziqli grafik qilib chizadi. Kamida 2 nuqta kerak; faqat xotirada.
 */
@Component
@RequiredArgsConstructor
public class WeightChartRenderer {

    public static final int MIN_POINTS = 2;
    private static final int HEIGHT = 300;
    private static final int LATEST_HEIGHT = 220;
    private static final int PLOT_LEFT = PAD + 90;
    private static final int PLOT_RIGHT = WIDTH - PAD - 30;
    private static final int PLOT_TOP = 128;
    private static final int PLOT_BOTTOM = 232;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM");

    private final Msg msg;

    public byte[] render(List<WeightPoint> points) {
        if (points.size() < MIN_POINTS) {
            throw new IllegalArgumentException("Need at least " + MIN_POINTS + " weight points");
        }
        BufferedImage image = image(HEIGHT);
        Graphics2D g = graphics(image);
        try {
            double min = points.stream().mapToDouble(p -> p.kg().doubleValue()).min().orElse(0);
            double max = points.stream().mapToDouble(p -> p.kg().doubleValue()).max().orElse(0);
            double pad = Math.max(0.5, (max - min) * 0.15);
            double lo = min - pad;
            double hi = max + pad;
            text(g, plain(msg.t("chart.weight_title")), PAD, 46, font(Font.BOLD, 28), TEXT);
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Double(PAD, 64, WIDTH - 2.0 * PAD, HEIGHT - 64 - 20, 28, 28));
            header(g, points);
            grid(g, lo, hi);
            line(g, points, lo, hi);
        } finally {
            g.dispose();
        }
        return png(image);
    }

    /** Bitta o'lchov (yoki hali yo'q): grafik o'rniga oxirgi vazn kartasi; kg va sana bo'sh bo'lishi mumkin. */
    public byte[] renderLatest(BigDecimal kg, LocalDate date) {
        BufferedImage image = image(LATEST_HEIGHT);
        Graphics2D g = graphics(image);
        try {
            text(g, plain(msg.t("chart.weight_title")), PAD, 46, font(Font.BOLD, 28), TEXT);
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Double(PAD, 64, WIDTH - 2.0 * PAD, LATEST_HEIGHT - 64 - 20, 28, 28));
            String value = kg == null ? msg.t("profile.none") : msg.t("chart.weight_now", kg(kg));
            text(g, value, PAD + 28, 140, font(Font.BOLD, 56), TEXT);
            if (date != null) {
                right(g, date.format(DAY), WIDTH - PAD - 28, 110, font(Font.PLAIN, 22), MUTED);
            }
            text(g, msg.t("chart.weight_hint"), PAD + 28, 176, font(Font.PLAIN, 20), MUTED);
        } finally {
            g.dispose();
        }
        return png(image);
    }

    private void header(Graphics2D g, List<WeightPoint> points) {
        BigDecimal first = points.get(0).kg();
        BigDecimal last = points.get(points.size() - 1).kg();
        text(g, msg.t("chart.weight_now", kg(last)), PAD + 24, 106, font(Font.BOLD, 36), TEXT);
        BigDecimal diff = last.subtract(first);
        String sign = diff.signum() < 0 ? "−" : "+";
        right(g, msg.t("chart.weight_change", sign + kg(diff.abs()), points.get(0).date().format(DAY)),
                WIDTH - PAD - 24, 106, font(Font.PLAIN, 22), MUTED);
    }

    private void grid(Graphics2D g, double lo, double hi) {
        for (int i = 0; i <= 3; i++) {
            double value = hi - (hi - lo) * i / 3;
            int y = PLOT_TOP + (PLOT_BOTTOM - PLOT_TOP) * i / 3;
            g.setColor(TRACK);
            g.drawLine(PLOT_LEFT, y, PLOT_RIGHT, y);
            right(g, String.format("%.1f", value), PLOT_LEFT - 12, y + 6, font(Font.PLAIN, 17), MUTED);
        }
    }

    private void line(Graphics2D g, List<WeightPoint> points, double lo, double hi) {
        int n = points.size();
        Path2D.Double path = new Path2D.Double();
        double[] xs = new double[n];
        double[] ys = new double[n];
        for (int i = 0; i < n; i++) {
            xs[i] = PLOT_LEFT + (PLOT_RIGHT - PLOT_LEFT) * (n == 1 ? 0.5 : (double) i / (n - 1));
            ys[i] = PLOT_BOTTOM - (PLOT_BOTTOM - PLOT_TOP) * (points.get(i).kg().doubleValue() - lo) / (hi - lo);
            if (i == 0) {
                path.moveTo(xs[i], ys[i]);
            } else {
                path.lineTo(xs[i], ys[i]);
            }
        }
        g.setColor(BLUE);
        g.setStroke(new BasicStroke(5, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(path);
        g.setStroke(new BasicStroke(1));
        for (int i = 0; i < n; i++) {
            g.setColor(PANEL);
            g.fill(new Ellipse2D.Double(xs[i] - 8, ys[i] - 8, 16, 16));
            g.setColor(BLUE);
            g.setStroke(new BasicStroke(4));
            g.draw(new Ellipse2D.Double(xs[i] - 7, ys[i] - 7, 14, 14));
        }
        g.setStroke(new BasicStroke(1));
        text(g, points.get(0).date().format(DAY), PLOT_LEFT - 20, PLOT_BOTTOM + 30, font(Font.PLAIN, 17), MUTED);
        right(g, points.get(n - 1).date().format(DAY), PLOT_RIGHT + 20, PLOT_BOTTOM + 30, font(Font.PLAIN, 17),
                MUTED);
    }

    private String kg(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString();
    }
}
