package org.platform.life_log.service.scheduling;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.service.contract.MealService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:30
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DraftExpiryJob {

    private final MealService mealService;
    private final Clock clock;

    @Scheduled(cron = "${lifelog.jobs.draft-expiry.cron:0 */30 * * * *}")
    public void expire() {
        Instant started = clock.instant();
        try {
            int cancelled = mealService.expireDrafts(Instant.now(clock));
            log.info("Draft expiry done. cancelled={}, tookMs={}",
                    cancelled, Duration.between(started, clock.instant()).toMillis());
        } catch (RuntimeException e) {
            log.error("Draft expiry failed. error={}", e.getClass().getSimpleName());
        }
    }
}
