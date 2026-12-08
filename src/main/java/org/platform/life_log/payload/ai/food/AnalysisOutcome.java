package org.platform.life_log.payload.ai.food;

import java.util.List;
import org.platform.life_log.payload.records.ModelSelection;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
// usageIds: shu natija uchun yozilgan ai_usage_log qatorlari (JSON qayta so'ralsa 2 ta)
public record AnalysisOutcome(AnalysisResult result, ModelSelection model, List<Long> usageIds) {

    public AnalysisOutcome(AnalysisResult result, ModelSelection model) {
        this(result, model, List.of());
    }
}
