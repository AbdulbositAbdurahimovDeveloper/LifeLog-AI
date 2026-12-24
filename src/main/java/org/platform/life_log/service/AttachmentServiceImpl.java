package org.platform.life_log.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Attachment;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.exception.ErrorMessageException;
import org.platform.life_log.enums.AttachmentKind;
import org.platform.life_log.payload.ai.ImageInput;
import org.platform.life_log.payload.records.StoredPhoto;
import org.platform.life_log.repository.AttachmentRepository;
import org.platform.life_log.service.contract.AttachmentService;
import org.platform.life_log.service.storage.contract.AttachmentStorage;
import org.platform.life_log.service.telegram.api.TelegramApi;
import org.platform.life_log.utils.ImageShrinker;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:50
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AttachmentServiceImpl implements AttachmentService {

    private static final String JPEG = "image/jpeg";
    // Kalitdagi sana UTC'da
    private static final DateTimeFormatter KEY_DATE =
            DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC);

    private final AttachmentRepository attachmentRepository;
    private final AttachmentStorage storage;
    private final TelegramApi telegramApi;
    private final Clock clock;
    private final AppProp appProp;

    // tranzaksiyasiz: Telegram va R2 kutilayotganda DB ulanishi band bo'lmasin
    @Override
    public StoredPhoto storeTelegramPhoto(AppUser u, List<PhotoSize> sizes, String mediaGroupId) {
        PhotoSize size = AttachmentService.choose(sizes);
        byte[] bytes = telegramApi.downloadFile(size.getFileId());

        Attachment attachment = save(u, bytes, size.getFileId(), size.getFileUniqueId(), mediaGroupId);
        return new StoredPhoto(attachment, bytes);
    }

    // tranzaksiyasiz: R2 kutilayotganda DB ulanishi band bo'lmasin
    @Override
    public StoredPhoto storeUpload(AppUser u, byte[] image) {
        byte[] jpeg = ImageShrinker.toJpeg(image)
                .orElseThrow(() -> new ErrorMessageException("REQUEST_INVALID", HttpStatus.BAD_REQUEST));
        return new StoredPhoto(save(u, jpeg, null, null, null), jpeg);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> presignedUrls(long mealId, Duration ttl) {
        return attachmentRepository.findAllByMealId(mealId).stream()
                .map(a -> storage.presignedGetUrl(a.getS3Key(), ttl))
                .toList();
    }

    private Attachment save(AppUser u, byte[] bytes, String fileId, String fileUniqueId, String mediaGroupId) {
        String key = keyOf(u.getId());
        storage.put(key, bytes, JPEG);

        Attachment attachment = new Attachment();
        attachment.setKind(AttachmentKind.PHOTO);
        attachment.setS3Key(key);
        attachment.setMimeType(JPEG);
        attachment.setSizeBytes((long) bytes.length);
        attachment.setTelegramFileId(fileId);
        attachment.setTelegramFileUniqueId(fileUniqueId);
        attachment.setMediaGroupId(mediaGroupId);
        attachment.setUploadedBy(u);
        try {
            attachment = attachmentRepository.save(attachment);
        } catch (RuntimeException e) {
            removeOrphan(key);
            throw e;
        }
        log.info("Photo stored. attachmentId={}, userId={}, size={}", attachment.getId(), u.getId(), bytes.length);
        return attachment;
    }

    private void removeOrphan(String key) {
        try {
            storage.delete(key);
        } catch (RuntimeException e) {
            log.warn(
                    "Photo file not removed, orphaned in storage. key={}, error={}",
                    key,
                    e.getClass().getSimpleName());
        }
    }

    @Override
    @Transactional
    public void linkToMeal(Meal meal, List<Attachment> attachments) {
        for (int i = 0; i < attachments.size(); i++) {
            attachmentRepository.link(meal.getId(), attachments.get(i).getId(), i + 1);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Attachment> firstForMeal(long mealId) {
        return attachmentRepository.findFirstByMealId(mealId);
    }

    @Override
    public byte[] bytesOf(Attachment attachment) {
        return storage.get(attachment.getS3Key());
    }

    @Override
    public List<ImageInput> imagesForMeal(long mealId) {
        try {
            return attachmentRepository.findAllByMealId(mealId).stream()
                    .map(a -> new ImageInput(
                            ImageShrinker.shrink(storage.get(a.getS3Key()), appProp.getAi().getImageMaxSide()),
                            a.getMimeType()))
                    .toList();
        } catch (RuntimeException e) {
            log.warn("Meal images not loaded. mealId={}, error={}", mealId, e.getClass().getSimpleName());
            return List.of();
        }
    }

    // Oxiridagi millisekundlar kalitni noyob qiladi: albomdagi rasmlar ketma-ket, har biri Telegram'dan yuklanadi
    private String keyOf(Long userId) {
        Instant now = clock.instant();
        return "users-%d-%s-%d.jpg".formatted(userId, KEY_DATE.format(now), now.toEpochMilli());
    }
}
