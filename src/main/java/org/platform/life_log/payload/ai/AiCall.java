package org.platform.life_log.payload.ai;

import java.util.List;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:00
 */
public record AiCall(String model, String systemPrompt, List<AiTurn> turns, boolean jsonOutput) {
}
