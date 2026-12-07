package org.platform.life_log.service.telegram.mapper;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import javax.imageio.ImageIO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/10/26 16:00
 *
 * PNG kartalar uchun umumiy ranglar va chizish yordamchilari (xotirada, diskka yozilmaydi).
 */
final class CardKit {

    static final int WIDTH = 760;
    static final int PAD = 36;
    static final Color BG = new Color(0x17, 0x1B, 0x26);
    static final Color PANEL = new Color(0x22, 0x28, 0x38);
    static final Color TEXT = new Color(0xF2, 0xF4, 0xF8);
    static final Color MUTED = new Color(0x93, 0x9C, 0xB0);
    static final Color TRACK = new Color(0x34, 0x3C, 0x50);
    static final Color GREEN = new Color(0x34, 0xC7, 0x59);
    static final Color ORANGE = new Color(0xFF, 0x95, 0x00);
    static final Color RED = new Color(0xFF, 0x3B, 0x30);
    static final Color BLUE = new Color(0x0A, 0x84, 0xFF);
    static final Color PURPLE = new Color(0xBF, 0x5A, 0xF2);

    private CardKit() {
    }

    static BufferedImage image(int height) {
        return new BufferedImage(WIDTH, height, BufferedImage.TYPE_INT_RGB);
    }

    /** Fon bilan to'ldirilgan, tekislangan (antialias) chizish konteksti. */
    static Graphics2D graphics(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(BG);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        return g;
    }

    static byte[] png(BufferedImage image) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(48 * 1024);
        try {
            ImageIO.write(image, "png", out);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    static Font font(int style, int size) {
        return new Font(Font.SANS_SERIF, style, size);
    }

    static void text(Graphics2D g, String value, int x, int y, Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        g.drawString(value, x, y);
    }

    /** Matn berilgan kenglikka sig'masa shrift 14 gacha kichraytiriladi. */
    static void fitted(
            Graphics2D g,
            String value,
            int x,
            int y,
            int maxWidth,
            int style,
            int size,
            Color color) {
        text(g, value, x, y, fit(g, value, maxWidth, style, size), color);
    }

    /** Markazlangan, kenglikka sig'masa shrifti kichrayadigan matn. */
    static void fittedCenter(
            Graphics2D g,
            String value,
            int cx,
            int y,
            int maxWidth,
            int style,
            int size,
            Color color) {
        center(g, value, cx, y, fit(g, value, maxWidth, style, size), color);
    }

    private static Font fit(
            Graphics2D g,
            String value,
            int maxWidth,
            int style,
            int size) {
        int fontSize = size;
        while (fontSize > 14 && g.getFontMetrics(font(style, fontSize)).stringWidth(value) > maxWidth) {
            fontSize--;
        }
        return font(style, fontSize);
    }

    static void center(Graphics2D g, String value, int cx, int y, Font font, Color color) {
        FontMetrics fm = g.getFontMetrics(font);
        text(g, value, cx - fm.stringWidth(value) / 2, y, font, color);
    }

    static void right(Graphics2D g, String value, int rightX, int y, Font font, Color color) {
        FontMetrics fm = g.getFontMetrics(font);
        text(g, value, rightX - fm.stringWidth(value), y, font, color);
    }

    // AWT standart shriftlarida emoji yo'q: matn boshidagi emoji/belgilar olib tashlanadi
    static String plain(String raw) {
        return raw.replaceFirst("^[^\\p{L}\\p{N}]+", "");
    }

    /** Uzun matn kartadan chiqib ketmasligi uchun "…" bilan qisqartiriladi. */
    static String ellipsis(Graphics2D g, String value, Font font, int maxWidth) {
        FontMetrics fm = g.getFontMetrics(font);
        String result = value;
        while (result.length() > 1 && fm.stringWidth(result) > maxWidth) {
            result = result.substring(0, result.length() - 2) + "…";
        }
        return result;
    }

    /** Ism yoki username: emoji va g'alati belgilarsiz (AWT shriftida chizilmaydi); bo'sh bo'lsa fallback. */
    static String drawableName(String firstName, String lastName, String username, String fallback) {
        String full = ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
        String raw = full.isEmpty() ? (username == null ? "" : username) : full;
        String clean = raw.replaceAll("[^\\p{L}\\p{N} ._'-]", "").trim();
        return clean.isEmpty() ? fallback : clean;
    }

    /** Avatar uchun birinchi harf yoki raqam. */
    static String initial(String name) {
        return name.codePoints()
                .filter(Character::isLetterOrDigit)
                .mapToObj(Character::toString)
                .findFirst()
                .orElse("?")
                .toUpperCase();
    }
}
