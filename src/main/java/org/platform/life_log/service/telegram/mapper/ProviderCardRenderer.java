package org.platform.life_log.service.telegram.mapper;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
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
 * Admin "Provayder" bo'limi kartalari. Tayyor rasmlar resources/provider-logos/ papkasidan o'qiladi va
 * o'zgartirilmasdan yuboriladi: providers.png (umumiy tanlash kartasi, hamma uchun bir xil) va har bir
 * provayder uchun openai.png, openrouter.png, anthropic.png, gemini.png. Fayl bo'lmasa yoki buzuq bo'lsa,
 * o'sha karta oddiy nom bilan chiziladi. Rasmlar diskka yozilmaydi.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProviderCardRenderer {

    private static final int HEIGHT = 200;
    private static final String DIR = "/provider-logos/";
    private static final String GENERAL = "providers";
    private static final List<String> EXTENSIONS = List.of("png", "jpg", "jpeg");
    private static final Map<AiProvider, Color> BRAND = Map.of(
            AiProvider.OPENAI, new Color(0x10, 0xA3, 0x7F),
            AiProvider.OPENROUTER, new Color(0x64, 0x67, 0xF2),
            AiProvider.ANTHROPIC, new Color(0xD9, 0x77, 0x57),
            AiProvider.GEMINI, new Color(0x42, 0x85, 0xF4));

    private final Msg msg;

    // Tayyor rasmlar ilova bilan birga yuklanadi: bir marta o'qiladi (fayl yo'q bo'lsa ham eslab qolinadi)
    private final Map<String, Optional<byte[]>> files = new ConcurrentHashMap<>();

    // Statik karta: hamma uchun bir xil, shuning uchun bir marta tayyorlanadi
    private volatile byte[] general;

    /** Provayderlarni tanlash kartasi. Shrift yo'q muhitda AWT xato berishi mumkin: chaqiruvchi matnga qaytadi. */
    public byte[] general() {
        byte[] cached = general;
        if (cached == null) {
            cached = file(GENERAL).orElseGet(this::drawGeneral);
            general = cached;
        }
        return cached;
    }

    /** Tanlangan provayderning kartasi. */
    public byte[] provider(AiProvider provider) {
        return file(provider.name().toLowerCase(Locale.ROOT)).orElseGet(() -> drawProvider(provider));
    }

    private Optional<byte[]> file(String name) {
        return files.computeIfAbsent(name, this::load);
    }

    private Optional<byte[]> load(String name) {
        for (String extension : EXTENSIONS) {
            try (InputStream in = getClass().getResourceAsStream(DIR + name + "." + extension)) {
                if (in == null) {
                    continue;
                }
                byte[] bytes = in.readAllBytes();
                // Buzuq fayl Telegram'ga bormasin: o'qib bo'lmasa karta nom bilan chiziladi
                if (ImageIO.read(new ByteArrayInputStream(bytes)) != null) {
                    return Optional.of(bytes);
                }
                log.warn("Provider image is not a readable picture. name={}", name);
            } catch (IOException | RuntimeException e) {
                log.warn("Provider image unreadable. name={}, error={}", name, e.getClass().getSimpleName());
            }
        }
        return Optional.empty();
    }

    // Zaxira: tayyor rasm bo'lmaganda provayder nomi
    private byte[] drawProvider(AiProvider provider) {
        BufferedImage image = image(HEIGHT);
        Graphics2D g = graphics(image);
        try {
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Double(PAD, 20, WIDTH - 2.0 * PAD, HEIGHT - 40, 28, 28));
            g.setColor(BRAND.get(provider));
            g.fill(new RoundRectangle2D.Double(PAD, 20, 12, HEIGHT - 40, 12, 12));
            int x = PAD + 36;
            fitted(g, name(provider), x, HEIGHT / 2 + 2, WIDTH - PAD - 28 - x, Font.BOLD, 54, TEXT);
            text(g, msg.t("admin.cards.pick_model"), x, HEIGHT / 2 + 40, font(Font.PLAIN, 22), MUTED);
        } finally {
            g.dispose();
        }
        return png(image);
    }

    // Zaxira: tayyor umumiy rasm bo'lmaganda sarlavha va provayder nomlari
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
                fitted(g, name(all[i]), tx, top + 34, left + (int) Math.round(width) - 6 - tx, Font.BOLD, 18, TEXT);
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
