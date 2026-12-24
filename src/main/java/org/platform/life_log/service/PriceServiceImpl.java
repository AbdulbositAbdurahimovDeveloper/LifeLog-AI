package org.platform.life_log.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.entity.ModelPrice;
import org.platform.life_log.enums.AdminAction;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.PriceSource;
import org.platform.life_log.payload.ai.ModelInfo;
import org.platform.life_log.payload.records.Price;
import org.platform.life_log.repository.ModelPriceRepository;
import org.platform.life_log.service.ai.pricing.OpenRouterIdMapper;
import org.platform.life_log.service.contract.AdminAuditService;
import org.platform.life_log.service.contract.PriceService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
@Service
@RequiredArgsConstructor
public class PriceServiceImpl implements PriceService {

    private final ModelPriceRepository repository;
    private final AdminAuditService audit;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Optional<Price> priceFor(AiProvider provider, String model, LocalDate date) {
        Optional<ModelPrice> own = repository.findLatest(provider, model, date);
        if (own.isEmpty() && provider != AiProvider.OPENROUTER) {
            own = OpenRouterIdMapper.map(provider, model)
                    .flatMap(id -> repository.findLatest(AiProvider.OPENROUTER, id, date));
        }
        return own.map(p -> new Price(p.getInputPerM(), p.getOutputPerM(), p.getSource().name()));
    }

    @Override
    @Transactional
    public void saveManual(
            AiProvider provider,
            String model,
            BigDecimal in,
            BigDecimal out,
            LocalDate from,
            AppUser admin) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("provider", provider.name());
        details.put("model", model);
        details.put("from", priceFor(provider, model, from)
                .map(old -> Map.of("input", old.inputPerM(), "output", old.outputPerM()))
                .orElse(null));
        details.put("to", Map.of("input", in, "output", out));
        ModelPrice row = repository.findByProviderAndModelAndEffectiveFrom(provider, model, from)
                .orElseGet(() -> newRow(provider, model, from));
        row.setInputPerM(in);
        row.setOutputPerM(out);
        row.setSource(PriceSource.ADMIN);
        row.setCheckedAt(clock.instant());
        repository.save(row);
        audit.record(admin, null, AdminAction.AI_PRICE_CHANGED, details);
    }

    @Override
    @Transactional
    public int syncFromOpenRouter(List<ModelInfo> catalog, LocalDate today) {
        int inserted = 0;
        for (ModelInfo info : catalog) {
            if (!hasPrice(info.inputPricePerM()) || !hasPrice(info.outputPricePerM())) {
                continue;
            }
            ModelPrice latest = repository.findLatest(AiProvider.OPENROUTER, info.id(), today).orElse(null);
            if (latest != null && samePrice(latest, info)) {
                latest.setCheckedAt(clock.instant());
            } else if (latest != null && latest.getEffectiveFrom().equals(today)) {
                // Shu kunda ikkinchi sync: unique (provider, model, effective_from) buzilmasin
                apply(latest, info);
            } else {
                ModelPrice row = newRow(AiProvider.OPENROUTER, info.id(), today);
                row.setSource(PriceSource.OPENROUTER);
                apply(row, info);
                inserted++;
            }
        }
        return inserted;
    }

    private ModelPrice newRow(AiProvider provider, String model, LocalDate from) {
        ModelPrice row = new ModelPrice();
        row.setProvider(provider);
        row.setModel(model);
        row.setEffectiveFrom(from);
        return row;
    }

    private void apply(ModelPrice row, ModelInfo info) {
        row.setInputPerM(info.inputPricePerM());
        row.setOutputPerM(info.outputPricePerM());
        row.setCheckedAt(clock.instant());
        repository.save(row);
    }

    // OpenRouter o'zgaruvchan narxli modellar uchun -1 qaytaradi
    private boolean hasPrice(BigDecimal value) {
        return value != null && value.signum() >= 0;
    }

    private boolean samePrice(ModelPrice row, ModelInfo info) {
        return row.getInputPerM().compareTo(info.inputPricePerM()) == 0
                && row.getOutputPerM().compareTo(info.outputPricePerM()) == 0;
    }
}
