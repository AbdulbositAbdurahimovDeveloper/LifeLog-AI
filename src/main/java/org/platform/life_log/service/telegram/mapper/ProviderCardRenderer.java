package org.platform.life_log.service.telegram.mapper;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

import static org.platform.life_log.service.telegram.mapper.CardKit.MUTED;
import static org.platform.life_log.service.telegram.mapper.CardKit.PAD;
import static org.platform.life_log.service.telegram.mapper.CardKit.PANEL;
import static org.platform.life_log.service.telegram.mapper.CardKit.TEXT;
import static org.platform.life_log.service.telegram.mapper.CardKit.WIDTH;
import static org.platform.life_log.service.telegram.mapper.CardKit.center;
import static org.platform.life_log.service.telegram.mapper.CardKit.fitted;
import static org.platform.life_log.service.telegram.mapper.CardKit.font;
import static org.platform.life_log.service.telegram.mapper.CardKit.graphics;
import static org.platform.life_log.service.telegram.mapper.CardKit.image;
import static org.platform.life_log.service.telegram.mapper.CardKit.png;
import static org.platform.life_log.service.telegram.mapper.CardKit.text;

/**
 * Created by: Abdulbosit
 * DateTime: 12/12/26 14:30
 *
 * Admin "Provayder" bo'limi kartalari: umumiy tanlash kartasi (hamma uchun bir xil, bir marta chiziladi va
 * xotirada saqlanadi) va har bir provayderning o'z kartasi (nom va rangli belgi). Rasmlar diskka yozilmaydi.
 */
@Component
@RequiredArgsConstructor
public class ProviderCardRenderer {

    private static final int HEIGHT = 200;
    private static final Map<AiProvider, Color> BRAND = Map.of(
            AiProvider.OPENAI, new Color(0x10, 0xA3, 0x7F),
            AiProvider.OPENROUTER, new Color(0x64, 0x67, 0xF2),
            AiProvider.ANTHROPIC, new Color(0xD9, 0x77, 0x57),
            AiProvider.GEMINI, new Color(0x42, 0x85, 0xF4));

    private final Msg msg;

    // Statik karta: hamma uchun bir xil, shuning uchun bir marta chiziladi
    private volatile byte[] general;

    /** Provayderlarni tanlash kartasi. Shrift yo'q muhitda AWT xato berishi mumkin: chaqiruvchi matnga qaytadi. */
    public byte[] general() {
        byte[] cached = general;
        if (cached == null) {
            cached = drawGeneral();
            general = cached;
        }
        return cached;
    }

    /** Tanlangan provayderning kartasi: katta rangli belgi va nomi. */
    public byte[] provider(AiProvider provider) {
        BufferedImage image = image(HEIGHT);
        Graphics2D g = graphics(image);
        try {
            Color brand = BRAND.get(provider);
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Double(PAD, 20, WIDTH - 2.0 * PAD, HEIGHT - 40, 28, 28));
            g.setColor(brand);
            g.fill(new RoundRectangle2D.Double(PAD, 20, 12, HEIGHT - 40, 12, 12));
            int size = 110;
            int left = PAD + 36;
            g.fill(new Ellipse2D.Double(left, (HEIGHT - size) / 2.0, size, size));
            String name = name(provider);
            center(g, name.substring(0, 1), left + size / 2, HEIGHT / 2 + 20, font(Font.BOLD, 62), TEXT);
            int x = left + size + 32;
            fitted(g, name, x, HEIGHT / 2 + 2, WIDTH - PAD - 28 - x, Font.BOLD, 54, TEXT);
            text(g, msg.t("admin.cards.pick_model"), x, HEIGHT / 2 + 40, font(Font.PLAIN, 22), MUTED);
        } finally {
            g.dispose();
        }
        return png(image);
    }

    private byte[] drawGeneral() {
        BufferedImage image = image(HEIGHT);
        Graphics2D g = graphics(image);
        try {
            text(g, msg.t("admin.cards.providers_title"), PAD, 62, font(Font.BOLD, 38), TEXT);
            text(g, msg.t("admin.cards.providers_hint"), PAD, 98, font(Font.PLAIN, 22), MUTED);
            AiProvider[] all = AiProvider.values();
            int gap = 12;
            double width = (WIDTH - 2.0 * PAD - gap * (all.length - 1)) / all.length;
            int top = 126;
            for (int i = 0; i < all.length; i++) {
                double left = PAD + i * (width + gap);
                g.setColor(PANEL);
                g.fill(new RoundRectangle2D.Double(left, top, width, 52, 18, 18));
                g.setColor(BRAND.get(all[i]));
                g.fill(new Ellipse2D.Double(left + 10, top + 13, 26, 26));
                int tx = (int) Math.round(left + 44);
                fitted(g, name(all[i]), tx, top + 34, (int) Math.round(left + width - 6) - tx, Font.BOLD, 18, TEXT);
            }
        } finally {
            g.dispose();
        }
        return png(image);
    }

    private String name(AiProvider provider) {
        return msg.t("admin.provider." + provider.name());
    }
}
