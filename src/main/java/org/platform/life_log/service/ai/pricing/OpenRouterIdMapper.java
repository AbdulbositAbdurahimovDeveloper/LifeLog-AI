package org.platform.life_log.service.ai.pricing;

import java.util.Optional;
import org.platform.life_log.enums.AiProvider;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
public final class OpenRouterIdMapper {

    private OpenRouterIdMapper() {}

    public static Optional<String> map(AiProvider provider, String model) {
        return Optional.of(switch (provider) {
            case OPENAI -> "openai/" + model;
            case GEMINI -> "google/" + model;
            case OPENROUTER -> model;
            case ANTHROPIC -> "anthropic/" + model
                    .replaceFirst("-\\d{8}$", "")
                    .replaceFirst("-(\\d+)-(\\d+)$", "-$1.$2");
        });
    }
}
