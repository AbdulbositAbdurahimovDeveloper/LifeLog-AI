package org.platform.life_log.utils;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import javax.imageio.ImageReadParam;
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
    // bundan katta rasm piksellar tashlab o'qiladi: xotiraga to'liq o'lchamda hech qachon tushmaydi
    private static final int MAX_DECODED_SIDE = 4096;
    private static final int MAX_STORED_SIDE = 2048;
    // bir vaqtda ochiladigan rasmlar soni: parallel so'rovlar xotirani birga to'ldirmasin
    private static final Semaphore DECODING = new Semaphore(2, true);

    private ImageShrinker() {
    }

    /** Istalgan o'qiladigan rasmni kichraytirib JPEG'ga o'tkazadi (metadata tushadi); yaroqsiz yoki juda katta bo'lsa bo'sh. */
    public static Optional<byte[]> toJpeg(byte[] image) {
        return convert(image, MAX_STORED_SIDE, true);
    }

    /** Uzun tomoni maxSide'dan katta bo'lsa nisbatni saqlab kichraytirib JPEG qaytaradi; aks holda yoki xatoda asl baytlar. */
    public static byte[] shrink(byte[] image, int maxSide) {
        return convert(image, maxSide, false).orElse(image);
    }

    // always=false: rasm allaqachon kichik bo'lsa dekodlanmaydi va bo'sh qaytadi
    private static Optional<byte[]> convert(byte[] image, int maxSide, boolean always) {
        DECODING.acquireUninterruptibly();
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(image))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                return Optional.empty();
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                int side = Math.max(width, height);
                if ((long) width * height > MAX_PIXELS || (!always && side <= maxSide)) {
                    return Optional.empty();
                }
                ImageReadParam param = reader.getDefaultReadParam();
                int step = (side + MAX_DECODED_SIDE - 1) / MAX_DECODED_SIDE;
                param.setSourceSubsampling(step, step, 0, 0);
                return toJpeg(reader.read(0, param), Math.min(1.0, (double) maxSide / side), width, height);
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        } finally {
            DECODING.release();
        }
    }

    private static Optional<byte[]> toJpeg(BufferedImage source, double scale, int width, int height) throws IOException {
        int targetWidth = Math.max(1, (int) Math.round(width * scale));
        int targetHeight = Math.max(1, (int) Math.round(height * scale));
        BufferedImage target = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = target.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(source, 0, 0, targetWidth, targetHeight, java.awt.Color.WHITE, null);
        } finally {
            g.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        return ImageIO.write(target, "jpg", out) ? Optional.of(out.toByteArray()) : Optional.empty();
    }
}
