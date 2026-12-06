package org.platform.life_log.service.scheduling;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.repository.ProcessedUpdateRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:55
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateCleanupJob {

    private static final Duration RETENTION = Duration.ofDays(7);

    private final ProcessedUpdateRepository processedUpdates;
    private final Clock clock;

    @Scheduled(
            cron = "${lifelog.jobs.update-cleanup.cron:0 30 4 * * *}",
            zone = "${lifelog.jobs.update-cleanup.zone:Asia/Tashkent}")
    public void cleanup() {
        Instant started = clock.instant();
        try {
            int deleted = processedUpdates.deleteOlderThan(started.minus(RETENTION));
            log.info("Update cleanup done. deleted={}, tookMs={}",
                    deleted, Duration.between(started, clock.instant()).toMillis());
        } catch (RuntimeException e) {
            log.error("Update cleanup failed. error={}", e.getClass().getSimpleName());
        }
    }
}
