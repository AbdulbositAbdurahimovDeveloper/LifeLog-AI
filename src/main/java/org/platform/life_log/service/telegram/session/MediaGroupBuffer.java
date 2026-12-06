package org.platform.life_log.service.telegram.session;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.service.contract.MealIntakeService;
import org.platform.life_log.service.contract.UserService;
import org.platform.life_log.service.telegram.dispatcher.UpdateDispatcher;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.photo.PhotoSize;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:59
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MediaGroupBuffer {

    private static final String KEY = "lifelog:mg:";
    private static final long TTL_SECONDS = 60;

    private final StringRedisTemplate redis;
    private final TaskScheduler scheduler;
    private final JsonMapper jsonMapper;
    private final AppProp appProp;
    private final UserService userService;
    private final UpdateDispatcher dispatcher;
    private final MealIntakeService intakeService;

    /** Albomning birinchi rasmi kelganda flush rejalashtiriladi, qolganlari ro'yxatga qo'shiladi. */
    public void add(AppUser u, long chatId, String mediaGroupId, List<PhotoSize> sizes, String caption) {
        String key = KEY + mediaGroupId;
        Entry entry = new Entry(
                u.getId(),
                u.getTelegramId(),
                chatId,
                caption,
                sizes.stream()
                        .map(Size::of)
                        .toList());
        Long length = redis.opsForList().rightPush(key, jsonMapper.writeValueAsString(entry));
        redis.expire(key, Duration.ofSeconds(TTL_SECONDS));
        if (length != null && length == 1) {
            scheduler.schedule(() -> flush(mediaGroupId), Instant.now().plus(appProp.getMeal().getAlbumWait()));
        }
    }

    private void flush(String mediaGroupId) {
        try {
            String key = KEY + mediaGroupId;
            List<String> raw = redis.opsForList().range(key, 0, -1);
            redis.delete(key);
            if (raw == null || raw.isEmpty()) {
                return;
            }
            List<Entry> entries = raw.stream()
                    .limit(appProp.getMeal().getMaxPhotos())
                    .map(json -> jsonMapper.readValue(json, Entry.class))
                    .toList();
            Entry first = entries.get(0);
            String caption = entries.stream()
                    .map(Entry::caption)
                    .filter(c -> c != null && !c.isBlank())
                    .findFirst()
                    .orElse(null);
            List<List<PhotoSize>> photos = entries.stream()
                    .map(e -> e.sizes().stream()
                            .map(Size::toPhotoSize)
                            .toList())
                    .toList();
            AppUser user = userService.get(first.userId());
            dispatcher.submitForUser(
                    first.telegramUserId(),
                    () -> intakeService.processPhotos(
                            user,
                            first.chatId(),
                            mediaGroupId,
                            photos,
                            caption));
        } catch (RuntimeException e) {
            log.error("Album flush failed. mediaGroupId={}, error={}", mediaGroupId, e.getClass().getSimpleName());
        }
    }

    record Entry(long userId, long telegramUserId, long chatId, String caption, List<Size> sizes) {
    }

    record Size(String fileId, String fileUniqueId, int width, int height, Integer fileSize) {

        static Size of(PhotoSize s) {
            return new Size(
                    s.getFileId(),
                    s.getFileUniqueId(),
                    s.getWidth(),
                    s.getHeight(),
                    s.getFileSize());
        }

        PhotoSize toPhotoSize() {
            return PhotoSize.builder()
                    .fileId(fileId)
                    .fileUniqueId(fileUniqueId)
                    .width(width)
                    .height(height)
                    .fileSize(fileSize)
                    .build();
        }
    }
}
