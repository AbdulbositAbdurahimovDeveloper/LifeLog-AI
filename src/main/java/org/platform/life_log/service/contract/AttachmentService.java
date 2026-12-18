package org.platform.life_log.service.contract;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Attachment;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.payload.ai.ImageInput;
import org.platform.life_log.payload.records.StoredPhoto;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:50
 */
public interface AttachmentService {

    int MAX_SIDE = 1600;

    StoredPhoto storeTelegramPhoto(AppUser u, List<PhotoSize> sizes, String mediaGroupId);

    /** Web yuklashi: rasm JPEG'ga o'tkaziladi va R2'ga yoziladi; yaroqsiz rasmda ErrorMessageException(REQUEST_INVALID). */
    StoredPhoto storeUpload(AppUser u, byte[] image);

    /** Ovqat rasmlarining vaqtinchalik o'qish havolalari (tartib bo'yicha). */
    List<String> presignedUrls(long mealId, Duration ttl);

    void linkToMeal(Meal meal, List<Attachment> attachments);

    Optional<Attachment> firstForMeal(long mealId);

    // Saqlashdagi (R2) nusxa; o'qib bo'lmasa StorageException
    byte[] bytesOf(Attachment attachment);

    // Saqlash xatosida bo'sh ro'yxat: aniqlashtirish rasmsiz davom etadi
    List<ImageInput> imagesForMeal(long mealId);

    // Uzun tomoni MAX_SIDE'dan oshmagan eng kattasi (yuza bo'yicha), bo'lmasa eng kichigi
    static PhotoSize choose(List<PhotoSize> sizes) {
        if (sizes == null || sizes.isEmpty()) {
            throw new IllegalArgumentException("sizes must not be empty");
        }
        Comparator<PhotoSize> byArea = Comparator.comparingLong(s -> (long) s.getWidth() * s.getHeight());
        return sizes.stream()
                .filter(s -> Math.max(s.getWidth(), s.getHeight()) <= MAX_SIDE)
                .max(byArea)
                .orElseGet(() -> sizes.stream().min(byArea).orElseThrow());
    }
}
