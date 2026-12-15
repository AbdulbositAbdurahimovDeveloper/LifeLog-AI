package org.platform.life_log.utils;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 12:00
 */
// AI tokeni rasm piksel o'lchamiga bog'liq (formatga emas): AI'ga ketadigan nusxa kichraytiriladi
public final class ImageShrinker {

    private ImageShrinker() {
    }

    /** Uzun tomoni maxSide'dan katta bo'lsa nisbatni saqlab kichraytirib JPEG qaytaradi; aks holda yoki xatoda asl baytlar. */
    public static byte[] shrink(byte[] image, int maxSide) {
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(image));
            if (source == null || Math.max(source.getWidth(), source.getHeight()) <= maxSide) {
                return image;
            }
            double scale = (double) maxSide / Math.max(source.getWidth(), source.getHeight());
            int width = Math.max(1, (int) Math.round(source.getWidth() * scale));
            int height = Math.max(1, (int) Math.round(source.getHeight() * scale));
            BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = target.createGraphics();
            try {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.drawImage(source, 0, 0, width, height, null);
            } finally {
                g.dispose();
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            return ImageIO.write(target, "jpg", out) ? out.toByteArray() : image;
        } catch (IOException | RuntimeException e) {
            return image;
        }
    }
}
