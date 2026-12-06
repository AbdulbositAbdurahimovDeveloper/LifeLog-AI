package org.platform.life_log.service;

import java.time.Clock;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.Attachment;
import org.platform.life_log.entity.Meal;
import org.platform.life_log.enums.AttachmentKind;
import org.platform.life_log.payload.ai.ImageInput;
import org.platform.life_log.payload.records.StoredPhoto;
import org.platform.life_log.repository.AttachmentRepository;
import org.platform.life_log.service.contract.AttachmentService;
import org.platform.life_log.service.storage.contract.AttachmentStorage;
import org.platform.life_log.service.telegram.api.TelegramApi;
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
    // s3_key NOT NULL: haqiqiy kalit id ma'lum bo'lgach qo'yiladi
    private static final String PENDING_KEY = "pending";

    private final AttachmentRepository attachmentRepository;
    private final AttachmentStorage storage;
    private final TelegramApi telegramApi;
    private final Clock clock;

    @Override
    @Transactional
    public StoredPhoto storeTelegramPhoto(AppUser u, List<PhotoSize> sizes, String mediaGroupId) {
        PhotoSize size = AttachmentService.choose(sizes);
        byte[] bytes = telegramApi.downloadFile(size.getFileId());

        Attachment attachment = new Attachment();
        attachment.setKind(AttachmentKind.PHOTO);
        attachment.setS3Key(PENDING_KEY);
        attachment.setMimeType(JPEG);
        attachment.setSizeBytes((long) bytes.length);
        attachment.setTelegramFileId(size.getFileId());
        attachment.setTelegramFileUniqueId(size.getFileUniqueId());
        attachment.setMediaGroupId(mediaGroupId);
        attachment.setUploadedBy(u);
        attachment = attachmentRepository.saveAndFlush(attachment);

        attachment.setS3Key(keyOf(u.getId(), attachment.getId()));
        storage.put(attachment.getS3Key(), bytes, JPEG);
        log.info("Photo stored. attachmentId={}, userId={}, size={}", attachment.getId(), u.getId(), bytes.length);
        return new StoredPhoto(attachment, bytes);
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
    public List<ImageInput> imagesForMeal(long mealId) {
        try {
            return attachmentRepository.findAllByMealId(mealId).stream()
                    .map(a -> new ImageInput(storage.get(a.getS3Key()), a.getMimeType()))
                    .toList();
        } catch (RuntimeException e) {
            log.warn("Meal images not loaded. mealId={}, error={}", mealId, e.getClass().getSimpleName());
            return List.of();
        }
    }

    private String keyOf(Long userId, Long attachmentId) {
        ZonedDateTime now = ZonedDateTime.now(clock.withZone(ZoneOffset.UTC));
        return "users/%d/%d/%02d/%d.jpg".formatted(userId, now.getYear(), now.getMonthValue(), attachmentId);
    }
}
