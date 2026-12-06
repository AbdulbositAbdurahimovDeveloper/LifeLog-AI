package org.platform.life_log.service.scheduling;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.service.ai.AiClient;
import org.platform.life_log.service.contract.PriceService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PriceSyncJob {

    private static final ZoneId ZONE = ZoneId.of("Asia/Tashkent");

    private final AiClient aiClient;
    private final PriceService priceService;
    private final Clock clock;

    @Scheduled(
            cron = "${lifelog.jobs.price-sync.cron:0 0 3 * * *}",
            zone = "${lifelog.jobs.price-sync.zone:Asia/Tashkent}")
    public void sync() {
        Instant started = clock.instant();
        try {
            LocalDate today = LocalDate.now(clock.withZone(ZONE));
            int inserted = priceService.syncFromOpenRouter(aiClient.listModels(AiProvider.OPENROUTER), today);
            log.info("Price sync done. inserted={}, tookMs={}",
                    inserted, Duration.between(started, clock.instant()).toMillis());
        } catch (RuntimeException e) {
            log.error("Price sync failed. error={}", e.getClass().getSimpleName());
        }
    }
}
