package org.platform.life_log.service.telegram.mapper;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.utils.Msg;
import org.springframework.stereotype.Component;

import static org.platform.life_log.service.telegram.mapper.CardKit.MUTED;
import static org.platform.life_log.service.telegram.mapper.CardKit.PAD;
import static org.platform.life_log.service.telegram.mapper.CardKit.PANEL;
import static org.platform.life_log.service.telegram.mapper.CardKit.TEXT;
import static org.platform.life_log.service.telegram.mapper.CardKit.WIDTH;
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
 * xotirada saqlanadi) va har bir provayderning o'z kartasi (logotip va yonida nomi). Logotiplar
 * resources/provider-logos/ papkasidan o'qiladi (openai.png, ...); fayl bo'lmasa karta faqat nom bilan chiqadi.
 * Rasmlar diskka yozilmaydi.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProviderCardRenderer {

    private static final int HEIGHT = 200;
    private static final String LOGO_DIR = "/provider-logos/";
    private static final List<String> LOGO_EXTENSIONS = List.of("png", "jpg", "jpeg");
    // Qora logotip ham ko'rinishi uchun logotip och fonli yumaloq kvadrat ustiga chiziladi
    private static final Color TILE = new Color(0xF5, 0xF6, 0xFA);
    private static final Map<AiProvider, Color> BRAND = Map.of(
            AiProvider.OPENAI, new Color(0x10, 0xA3, 0x7F),
            AiProvider.OPENROUTER, new Color(0x64, 0x67, 0xF2),
            AiProvider.ANTHROPIC, new Color(0xD9, 0x77, 0x57),
            AiProvider.GEMINI, new Color(0x42, 0x85, 0xF4));

    private final Msg msg;

    // Logotiplar ilova bilan birga yuklanadi: bir marta o'qiladi (fayl yo'q bo'lsa ham eslab qolinadi)
    private final Map<AiProvider, Optional<BufferedImage>> logos = new ConcurrentHashMap<>();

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

    /** Tanlangan provayderning kartasi: logotip va yonida nomi. */
    public byte[] provider(AiProvider provider) {
        BufferedImage image = image(HEIGHT);
        Graphics2D g = graphics(image);
        try {
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Double(PAD, 20, WIDTH - 2.0 * PAD, HEIGHT - 40, 28, 28));
            g.setColor(BRAND.get(provider));
            g.fill(new RoundRectangle2D.Double(PAD, 20, 12, HEIGHT - 40, 12, 12));
            int x = PAD + 36;
            Optional<BufferedImage> logo = logo(provider);
            if (logo.isPresent()) {
                int size = 120;
                drawLogo(g, logo.get(), x, (HEIGHT - size) / 2, size);
                x += size + 32;
            }
            fitted(g, name(provider), x, HEIGHT / 2 + 2, WIDTH - PAD - 28 - x, Font.BOLD, 54, TEXT);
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
                int left = (int) Math.round(PAD + i * (width + gap));
                g.setColor(PANEL);
                g.fill(new RoundRectangle2D.Double(left, top, width, 52, 18, 18));
                int tx = left + 16;
                Optional<BufferedImage> logo = logo(all[i]);
                if (logo.isPresent()) {
                    drawLogo(g, logo.get(), left + 8, top + 11, 30);
                    tx = left + 46;
                }
                fitted(g, name(all[i]), tx, top + 34, left + (int) Math.round(width) - 6 - tx, Font.BOLD, 18, TEXT);
            }
        } finally {
            g.dispose();
        }
        return png(image);
    }

    // Och fonli yumaloq kvadrat va uning ichida nisbati saqlangan, tekislangan logotip
    private void drawLogo(
            Graphics2D g,
            BufferedImage logo,
            int x,
            int y,
            int size) {
        g.setColor(TILE);
        g.fill(new RoundRectangle2D.Double(x, y, size, size, size * 0.24, size * 0.24));
        int inner = size - 2 * (int) Math.round(size * 0.14);
        double ratio = Math.min((double) inner / logo.getWidth(), (double) inner / logo.getHeight());
        int w = Math.max(1, (int) Math.round(logo.getWidth() * ratio));
        int h = Math.max(1, (int) Math.round(logo.getHeight() * ratio));
        g.drawImage(scaled(logo, w, h), x + (size - w) / 2, y + (size - h) / 2, null);
    }

    // Katta rasmni bir yo'la emas, yarmlab kichraytirish: aks holda chetlari tishlanib qoladi
    private BufferedImage scaled(BufferedImage source, int width, int height) {
        BufferedImage current = source;
        int w = source.getWidth();
        int h = source.getHeight();
        while (w / 2 >= width && h / 2 >= height) {
            w /= 2;
            h /= 2;
            current = resize(current, w, h);
        }
        return resize(current, width, height);
    }

    private BufferedImage resize(BufferedImage source, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(source, 0, 0, width, height, null);
        } finally {
            g.dispose();
        }
        return result;
    }

    private Optional<BufferedImage> logo(AiProvider provider) {
        return logos.computeIfAbsent(provider, this::loadLogo);
    }

    private Optional<BufferedImage> loadLogo(AiProvider provider) {
        String base = LOGO_DIR + provider.name().toLowerCase(Locale.ROOT) + ".";
        for (String extension : LOGO_EXTENSIONS) {
            try (InputStream in = getClass().getResourceAsStream(base + extension)) {
                BufferedImage image = in == null ? null : ImageIO.read(in);
                if (image != null) {
                    return Optional.of(image);
                }
            } catch (IOException | RuntimeException e) {
                // Buzuq fayl kartani to'xtatmaydi: shu provayder faqat nom bilan chiqadi
                log.warn("Provider logo unreadable. provider={}, error={}", provider, e.getClass().getSimpleName());
            }
        }
        return Optional.empty();
    }

    private String name(AiProvider provider) {
        return msg.t("admin.provider." + provider.name());
    }
}
