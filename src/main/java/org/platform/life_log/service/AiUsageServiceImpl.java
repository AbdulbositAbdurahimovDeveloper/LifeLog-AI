package org.platform.life_log.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AiUsageLog;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.records.UsageRecord;
import org.platform.life_log.repository.AiUsageLogRepository;
import org.platform.life_log.service.ai.pricing.CostCalculator;
import org.platform.life_log.service.contract.AiUsageService;
import org.platform.life_log.service.contract.PriceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
@Service
@RequiredArgsConstructor
public class AiUsageServiceImpl implements AiUsageService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Tashkent");

    private final AiUsageLogRepository repository;
    private final PriceService priceService;
    private final Clock clock;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    // alohida tranzaksiya: chaqiruvchi rollback qilsa ham AI xarajati yozuvi saqlanadi
    public long record(UsageRecord r) {
        AiCompletion completion = r.completion();
        AiUsageLog entry = new AiUsageLog();
        entry.setUser(r.user());
        entry.setProvider(r.model().provider());
        entry.setModel(r.model().model());
        entry.setPurpose(r.purpose());
        entry.setSuccess(r.success());
        entry.setErrorCode(r.errorCode());
        entry.setMealId(r.mealId());
        if (completion != null) {
            entry.setInputTokens(completion.inputTokens());
            entry.setOutputTokens(completion.outputTokens());
            entry.setLatencyMs(completion.latencyMs());
            entry.setCostUsd(costOf(r, completion));
        }
        return repository.save(entry).getId();
    }

    @Override
    public void linkToMeal(List<Long> usageIds, long mealId) {
        if (!usageIds.isEmpty()) {
            repository.linkToMeal(usageIds, mealId);
        }
    }

    private BigDecimal costOf(UsageRecord r, AiCompletion completion) {
        if (completion.reportedCostUsd() != null) {
            return completion.reportedCostUsd();
        }
        LocalDate today = LocalDate.now(clock.withZone(ZONE));
        return priceService.priceFor(r.model().provider(), r.model().model(), today)
                .map(price -> CostCalculator.cost(price, completion.inputTokens(), completion.outputTokens()))
                .orElse(null);
    }
}
