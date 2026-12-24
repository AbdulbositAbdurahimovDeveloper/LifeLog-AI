package org.platform.life_log.service.contract;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.ai.ModelInfo;
import org.platform.life_log.payload.records.Price;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
public interface PriceService {

    // O'z qatori (date'dan oldingi eng oxirgisi); bo'lmasa (provider OPENROUTER emas) OpenRouter'dagi mos qator
    Optional<Price> priceFor(AiProvider provider, String model, LocalDate date);

    /** Jurnalga yoziladi (eski va yangi narx). */
    void saveManual(
            AiProvider provider,
            String model,
            BigDecimal in,
            BigDecimal out,
            LocalDate from,
            AppUser admin);

    // Faqat narx o'zgarganda qator qo'shadi; qo'shilganlar sonini qaytaradi
    int syncFromOpenRouter(List<ModelInfo> catalog, LocalDate today);
}
