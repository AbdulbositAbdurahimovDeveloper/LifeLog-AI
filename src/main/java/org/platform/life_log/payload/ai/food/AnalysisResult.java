package org.platform.life_log.payload.ai.food;

import java.util.List;
import org.platform.life_log.enums.InputKind;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
// rawJson: modeldan kelgan {...} matni, keyingi aniqlashtirishda ASSISTANT turni sifatida qaytariladi
public record AnalysisResult(
        boolean isFood,
        InputKind kind,
        List<FoodItemEstimate> items,
        List<AiQuestion> questions,
        String note,
        String rawJson) {
}
