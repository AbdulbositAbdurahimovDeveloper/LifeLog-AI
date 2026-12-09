package org.platform.life_log.service.telegram.mapper;

import static org.platform.life_log.service.telegram.mapper.CardKit.MUTED;
import static org.platform.life_log.service.telegram.mapper.CardKit.ORANGE;
import static org.platform.life_log.service.telegram.mapper.CardKit.PAD;
import static org.platform.life_log.service.telegram.mapper.CardKit.PANEL;
import static org.platform.life_log.service.telegram.mapper.CardKit.TEXT;
import static org.platform.life_log.service.telegram.mapper.CardKit.WIDTH;
import static org.platform.life_log.service.telegram.mapper.CardKit.center;
import static org.platform.life_log.service.telegram.mapper.CardKit.font;
import static org.platform.life_log.service.telegram.mapper.CardKit.graphics;
import static org.platform.life_log.service.telegram.mapper.CardKit.image;
import static org.platform.life_log.service.telegram.mapper.CardKit.png;

import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 15:00
 *
 * Ovqat rasmi Telegram'dan ham, saqlashdan ham olinmaganda yuboriladigan "rasm yo'q" kartasi (faqat xotirada).
 */
@Component
@RequiredArgsConstructor
public class PhotoPlaceholderRenderer {

    private static final int HEIGHT = 440;
    private static final int ICON_WIDTH = 180;
    private static final int ICON_HEIGHT = 130;

    private final Msg msg;

    public byte[] render() {
        BufferedImage image = image(HEIGHT);
        Graphics2D g = graphics(image);
        try {
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Double(PAD, PAD, WIDTH - 2.0 * PAD, HEIGHT - 2.0 * PAD, 28, 28));
            icon(g, WIDTH / 2.0, 180);
            center(g, msg.t("history.photo_missing"), WIDTH / 2, 330, font(Font.BOLD, 32), TEXT);
            center(g, msg.t("history.photo_missing_hint"), WIDTH / 2, 372, font(Font.PLAIN, 22), MUTED);
        } finally {
            g.dispose();
        }
        return png(image);
    }

    // Surat belgisi: ramka, quyosh va tog'lar; ustidan chiziladigan to'q sariq chiziq "rasm yo'q" degani
    private void icon(Graphics2D g, double cx, double cy) {
        double left = cx - ICON_WIDTH / 2.0;
        double top = cy - ICON_HEIGHT / 2.0;
        double bottom = top + ICON_HEIGHT;
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(MUTED);
        g.draw(new RoundRectangle2D.Double(left, top, ICON_WIDTH, ICON_HEIGHT, 20, 20));
        g.fill(new Ellipse2D.Double(left + 118, top + 22, 26, 26));
        Path2D mountains = new Path2D.Double();
        mountains.moveTo(left + 16, bottom - 16);
        mountains.lineTo(left + 70, top + 52);
        mountains.lineTo(left + 108, bottom - 38);
        mountains.lineTo(left + 130, top + 70);
        mountains.lineTo(left + ICON_WIDTH - 16, bottom - 16);
        g.draw(mountains);
        g.setColor(ORANGE);
        g.draw(new Line2D.Double(left - 14, bottom + 14, left + ICON_WIDTH + 14, top - 14));
    }
}
