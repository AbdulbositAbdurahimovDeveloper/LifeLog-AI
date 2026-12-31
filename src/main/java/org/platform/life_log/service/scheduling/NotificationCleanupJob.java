package org.platform.life_log.service.scheduling;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.repository.NotificationRepository;
import org.platform.life_log.repository.PushTokenRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/31/26 18:22
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationCleanupJob {

    private static final Duration NOTIFICATION_RETENTION = Duration.ofDays(90);

    private final NotificationRepository notifications;
    private final PushTokenRepository pushTokens;
    private final AppProp appProp;
    private final Clock clock;

    @Scheduled(
            cron = "${lifelog.jobs.notification-cleanup.cron:0 40 4 * * *}",
            zone = "${lifelog.jobs.notification-cleanup.zone:Asia/Tashkent}")
    public void cleanup() {
        Instant now = clock.instant();
        try {
            int oldNotifications = notifications.deleteOlderThan(now.minus(NOTIFICATION_RETENTION));
            int oldTokens = pushTokens.deleteUnseenSince(now.minus(appProp.getWeb().getRefreshTtl()));
            log.info("Notification cleanup done. notifications={}, tokens={}", oldNotifications, oldTokens);
        } catch (RuntimeException e) {
            log.error("Notification cleanup failed. error={}", e.getClass().getSimpleName());
        }
    }
}
