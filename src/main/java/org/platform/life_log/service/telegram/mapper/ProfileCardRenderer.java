package org.platform.life_log.service.telegram.mapper;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.UserProfile;
import org.platform.life_log.service.contract.ProfileService;
import org.platform.life_log.utils.Msg;
import org.platform.life_log.utils.Numbers;
import org.springframework.stereotype.Component;

import static org.platform.life_log.service.telegram.mapper.CardKit.BG;
import static org.platform.life_log.service.telegram.mapper.CardKit.BLUE;
import static org.platform.life_log.service.telegram.mapper.CardKit.GREEN;
import static org.platform.life_log.service.telegram.mapper.CardKit.MUTED;
import static org.platform.life_log.service.telegram.mapper.CardKit.ORANGE;
import static org.platform.life_log.service.telegram.mapper.CardKit.PAD;
import static org.platform.life_log.service.telegram.mapper.CardKit.PANEL;
import static org.platform.life_log.service.telegram.mapper.CardKit.PURPLE;
import static org.platform.life_log.service.telegram.mapper.CardKit.RED;
import static org.platform.life_log.service.telegram.mapper.CardKit.TEXT;
import static org.platform.life_log.service.telegram.mapper.CardKit.WIDTH;
import static org.platform.life_log.service.telegram.mapper.CardKit.center;
import static org.platform.life_log.service.telegram.mapper.CardKit.font;
import static org.platform.life_log.service.telegram.mapper.CardKit.graphics;
import static org.platform.life_log.service.telegram.mapper.CardKit.image;
import static org.platform.life_log.service.telegram.mapper.CardKit.plain;
import static org.platform.life_log.service.telegram.mapper.CardKit.png;
import static org.platform.life_log.service.telegram.mapper.CardKit.right;
import static org.platform.life_log.service.telegram.mapper.CardKit.text;

/**
 * Created by: Abdulbosit
 * DateTime: 12/11/26 11:00
 *
 * Profil kartasi: har foydalanuvchi uchun o'z ma'lumotidan (ism, jins, yosh, vazn, bo'y, norma, BMI)
 * chiziladi. Rasm faqat xotirada yaratiladi va to'g'ridan-to'g'ri Telegram'ga yuboriladi:
 * diskka ham, S3'ga ham yozilmaydi.
 */
@Component
@RequiredArgsConstructor
public class ProfileCardRenderer {

    private static final Color PINK = new Color(0xFF, 0x6B, 0xA8);
    private static final int AVATAR = 92;
    private static final int TILES_TOP = 140;
    private static final int TILE_HEIGHT = 96;
    private static final int TILE_GAP = 16;
    private static final int BMI_TOP = 262;
    private static final int HEIGHT_WITH_BMI = 340;
    private static final int HEIGHT_PLAIN = 260;

    // BMI shkalasi: chegaralar va ranglar (kam vazn, me'yor, ortiqcha, semizlik)
    private static final double[] BMI_LIMITS = {15, 18.5, 25, 30, 40};
    private static final Color[] BMI_COLORS = {BLUE, GREEN, ORANGE, RED};
    private static final String[] BMI_KEYS = {"UNDER", "NORMAL", "OVER", "OBESE"};

    private final ProfileService profileService;
    private final Msg msg;

    /** PNG baytlari. Shrift yo'q muhitda AWT xato berishi mumkin: chaqiruvchi matnga qaytadi. */
    public byte[] render(AppUser u, UserProfile p) {
        OptionalDouble bmi = bmi(p);
        BufferedImage image = image(bmi.isPresent() ? HEIGHT_WITH_BMI : HEIGHT_PLAIN);
        Graphics2D g = graphics(image);
        try {
            header(g, u, p);
            tiles(g, p);
            if (bmi.isPresent()) {
                bmiBar(g, bmi.getAsDouble());
            }
        } finally {
            g.dispose();
        }
        return png(image);
    }

    private void header(Graphics2D g, AppUser u, UserProfile p) {
        String name = name(u);
        int top = 28;
        g.setColor(p.getSex() == null ? PURPLE : switch (p.getSex()) {
            case MALE -> BLUE;
            case FEMALE -> PINK;
        });
        g.fill(new Ellipse2D.Double(PAD, top, AVATAR, AVATAR));
        center(g, initial(name), PAD + AVATAR / 2, top + 62, font(Font.BOLD, 44), TEXT);
        int x = PAD + AVATAR + 24;
        int room = WIDTH - PAD - x;
        Font big = font(Font.BOLD, 34);
        Font small = font(Font.PLAIN, 22);
        text(g, fit(g, name, big, room), x, top + 40, big, TEXT);
        text(g, fit(g, subtitle(p), small, room), x, top + 76, small, MUTED);
    }

    private void tiles(Graphics2D g, UserProfile p) {
        String none = msg.t("profile.none");
        List<String[]> items = List.of(
                new String[] {
                        msg.t("profile.edit.WEIGHT"),
                        p.getWeightKg() == null
                                ? none
                                : msg.t("profile.unit.kg", p.getWeightKg().stripTrailingZeros().toPlainString())},
                new String[] {
                        msg.t("profile.edit.HEIGHT"),
                        p.getHeightCm() == null ? none : msg.t("profile.unit.cm", String.valueOf(p.getHeightCm()))},
                new String[] {
                        msg.t("profile.edit.TARGET"),
                        p.getDailyTargetKcal() == null
                                ? none
                                : msg.t("profile.unit.kcal", Numbers.group(p.getDailyTargetKcal()))});
        double width = (WIDTH - 2.0 * PAD - 2 * TILE_GAP) / 3;
        for (int i = 0; i < items.size(); i++) {
            double left = PAD + i * (width + TILE_GAP);
            g.setColor(PANEL);
            g.fill(new RoundRectangle2D.Double(left, TILES_TOP, width, TILE_HEIGHT, 24, 24));
            int cx = (int) Math.round(left + width / 2);
            center(g, items.get(i)[1], cx, TILES_TOP + 50, font(Font.BOLD, 32), TEXT);
            center(g, items.get(i)[0], cx, TILES_TOP + 80, font(Font.PLAIN, 20), MUTED);
        }
    }

    private void bmiBar(Graphics2D g, double bmi) {
        int zone = zone(bmi);
        Font label = font(Font.BOLD, 26);
        text(g, msg.t("card.bmi", String.format(Locale.ROOT, "%.1f", bmi)), PAD, BMI_TOP + 18, label, TEXT);
        right(g, msg.t("card.bmi." + BMI_KEYS[zone]), WIDTH - PAD, BMI_TOP + 18, label, BMI_COLORS[zone]);
        double barLeft = PAD;
        double barWidth = WIDTH - 2.0 * PAD;
        double barTop = BMI_TOP + 40;
        g.setClip(new RoundRectangle2D.Double(barLeft, barTop, barWidth, 14, 14, 14));
        for (int i = 0; i < BMI_COLORS.length; i++) {
            g.setColor(BMI_COLORS[i]);
            double from = position(BMI_LIMITS[i]);
            double to = position(BMI_LIMITS[i + 1]);
            g.fill(new Rectangle2D.Double(barLeft + from * barWidth, barTop, (to - from) * barWidth, 14));
        }
        g.setClip(null);
        double mx = barLeft + position(bmi) * barWidth;
        g.setColor(TEXT);
        g.fill(new Ellipse2D.Double(mx - 12, barTop - 5, 24, 24));
        g.setColor(BG);
        g.setStroke(new BasicStroke(4));
        g.draw(new Ellipse2D.Double(mx - 12, barTop - 5, 24, 24));
    }

    private OptionalDouble bmi(UserProfile p) {
        // 18 yoshgacha kattalar BMI shkalasi to'g'ri kelmaydi
        if (p.getHeightCm() == null || p.getWeightKg() == null || profileService.isUnderage(p)) {
            return OptionalDouble.empty();
        }
        double meters = p.getHeightCm() / 100.0;
        return OptionalDouble.of(p.getWeightKg().doubleValue() / (meters * meters));
    }

    private int zone(double bmi) {
        for (int i = 1; i < BMI_COLORS.length; i++) {
            if (bmi < BMI_LIMITS[i]) {
                return i - 1;
            }
        }
        return BMI_COLORS.length - 1;
    }

    // 0..1 oralig'ida: shkaladan chiqib ketgan qiymat chetga yopishadi
    private double position(double bmi) {
        double min = BMI_LIMITS[0];
        double max = BMI_LIMITS[BMI_LIMITS.length - 1];
        return (Math.max(min, Math.min(max, bmi)) - min) / (max - min);
    }

    private String subtitle(UserProfile p) {
        List<String> parts = new ArrayList<>();
        if (p.getSex() != null) {
            parts.add(plain(msg.t("profile.sex." + p.getSex().name())));
        }
        if (p.getBirthYear() != null) {
            parts.add(msg.t("card.age", String.valueOf(profileService.age(p))));
        }
        if (p.getGoal() != null) {
            parts.add(plain(msg.t("profile.goal." + p.getGoal().name())));
        }
        return String.join(" · ", parts);
    }

    // AWT shriftlarida emoji yo'q: faqat harf, raqam va oddiy belgilar chiziladi
    private String name(AppUser u) {
        String full = ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                + (u.getLastName() == null ? "" : u.getLastName())).trim();
        String raw = full.isEmpty() ? (u.getUsername() == null ? "" : u.getUsername()) : full;
        String clean = raw.replaceAll("[^\\p{L}\\p{N} ._'-]", "").trim();
        return clean.isEmpty() ? plain(msg.t("menu.profile")) : clean;
    }

    private String initial(String name) {
        return name.codePoints()
                .filter(Character::isLetterOrDigit)
                .mapToObj(Character::toString)
                .findFirst()
                .orElse("?")
                .toUpperCase();
    }

    // Uzun matn kartadan chiqib ketmasligi uchun "…" bilan qisqartiriladi
    private String fit(Graphics2D g, String value, Font font, int maxWidth) {
        FontMetrics fm = g.getFontMetrics(font);
        String result = value;
        while (result.length() > 1 && fm.stringWidth(result) > maxWidth) {
            result = result.substring(0, result.length() - 2) + "…";
        }
        return result;
    }
}
