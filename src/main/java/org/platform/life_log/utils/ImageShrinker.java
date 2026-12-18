package org.platform.life_log.utils;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Optional;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.ImageIO;

/**
 * Created by: Abdulbosit
 * DateTime: 12/15/26 12:00
 */
// AI tokeni rasm piksel o'lchamiga bog'liq (formatga emas): AI'ga ketadigan nusxa kichraytiriladi
public final class ImageShrinker {

    // dekodlashdan oldin tekshiriladi: kichik fayl ichidagi ulkan rasm xotirani to'ldirmasin
    private static final long MAX_PIXELS = 50_000_000L;

    private ImageShrinker() {
    }

    /** Istalgan o'qiladigan rasmni JPEG'ga o'tkazadi (metadata tushadi); yaroqsiz yoki juda katta bo'lsa bo'sh. */
    public static Optional<byte[]> toJpeg(byte[] image) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(image))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                return Optional.empty();
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in);
                if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                    return Optional.empty();
                }
                BufferedImage source = reader.read(0);
                BufferedImage rgb = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_RGB);
                Graphics2D g = rgb.createGraphics();
                try {
                    g.drawImage(source, 0, 0, java.awt.Color.WHITE, null);
                } finally {
                    g.dispose();
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                return ImageIO.write(rgb, "jpg", out) ? Optional.of(out.toByteArray()) : Optional.empty();
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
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
