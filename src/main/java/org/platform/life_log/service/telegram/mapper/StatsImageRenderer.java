package org.platform.life_log.service.telegram.mapper;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.payload.records.UsageSummary;
import org.platform.life_log.utils.DateText;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

import static org.platform.life_log.service.telegram.mapper.CardKit.BLUE;
import static org.platform.life_log.service.telegram.mapper.CardKit.GREEN;
import static org.platform.life_log.service.telegram.mapper.CardKit.MUTED;
import static org.platform.life_log.service.telegram.mapper.CardKit.PAD;
import static org.platform.life_log.service.telegram.mapper.CardKit.PANEL;
import static org.platform.life_log.service.telegram.mapper.CardKit.PURPLE;
import static org.platform.life_log.service.telegram.mapper.CardKit.TEXT;
import static org.platform.life_log.service.telegram.mapper.CardKit.WIDTH;
import static org.platform.life_log.service.telegram.mapper.CardKit.center;
import static org.platform.life_log.service.telegram.mapper.CardKit.fittedCenter;
import static org.platform.life_log.service.telegram.mapper.CardKit.font;
import static org.platform.life_log.service.telegram.mapper.CardKit.graphics;
import static org.platform.life_log.service.telegram.mapper.CardKit.image;
import static org.platform.life_log.service.telegram.mapper.CardKit.png;
import static org.platform.life_log.service.telegram.mapper.CardKit.right;
import static org.platform.life_log.service.telegram.mapper.CardKit.text;

/**
 * Created by: Abdulbosit
 * DateTime: 12/7/26 02:00
 *
 * Admin "Statistika" rasmi: bugun, shu oy va jami AI so'rovlari hamda xarajati. Rasm faqat xotirada
 * yaratiladi, diskka yozilmaydi.
 */
@Component
@RequiredArgsConstructor
public class StatsImageRenderer {

    private static final int HEIGHT = 224;
    private static final int TILES_TOP = 72;
    private static final int TILE_HEIGHT = 132;
    private static final int TILE_GAP = 14;

    private final Msg msg;
    private final DateText dates;

    /** PNG baytlari. Shrift yo'q muhitda AWT xato berishi mumkin: chaqiruvchi matnga qaytadi. */
    public byte[] render(
            LocalDate date,
            UsageSummary today,
            UsageSummary month,
            UsageSummary total) {
        BufferedImage image = image(HEIGHT);
        Graphics2D g = graphics(image);
        try {
            text(g, msg.t("admin.cards.stats_title"), PAD, 50, font(Font.BOLD, 28), TEXT);
            right(g, dates.full(date), WIDTH - PAD, 48, font(Font.PLAIN, 22), MUTED);
            double width = (WIDTH - 2.0 * PAD - 2 * TILE_GAP) / 3;
            tile(g, 0, width, msg.t("admin.cards.stats_today"), today, GREEN);
            tile(g, 1, width, msg.t("admin.cards.stats_month"), month, BLUE);
            tile(g, 2, width, msg.t("admin.cards.stats_total"), total, PURPLE);
        } finally {
            g.dispose();
        }
        return png(image);
    }

    private void tile(
            Graphics2D g,
            int index,
            double width,
            String label,
            UsageSummary s,
            Color accent) {
        double left = PAD + index * (width + TILE_GAP);
        g.setColor(PANEL);
        g.fill(new RoundRectangle2D.Double(left, TILES_TOP, width, TILE_HEIGHT, 22, 22));
        g.setColor(accent);
        g.fill(new RoundRectangle2D.Double(left + 18, TILES_TOP + 14, width - 36, 5, 5, 5));
        int cx = (int) Math.round(left + width / 2);
        int room = (int) width - 24;
        center(g, label, cx, TILES_TOP + 46, font(Font.PLAIN, 19), MUTED);
        fittedCenter(g, Numbers.group(s.requests()), cx, TILES_TOP + 88, room, Font.BOLD, 40, TEXT);
        fittedCenter(g, cost(s), cx, TILES_TOP + 116, room, Font.BOLD, 20, accent);
    }

    private String cost(UsageSummary s) {
        BigDecimal cost = s.requests() == 0 ? BigDecimal.ZERO : s.costUsd();
        String requests = msg.t("admin.cards.requests");
        return cost == null ? requests : requests + " · $" + cost.setScale(4, RoundingMode.HALF_UP).toPlainString();
    }
}
