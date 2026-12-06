package org.platform.life_log.payload.ai.food;

import org.platform.life_log.payload.records.ModelSelection;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
public record AnalysisOutcome(AnalysisResult result, ModelSelection model) {
}
