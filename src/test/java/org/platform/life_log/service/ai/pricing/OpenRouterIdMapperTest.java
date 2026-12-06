package org.platform.life_log.service.ai.pricing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.platform.life_log.enums.AiProvider.ANTHROPIC;
import static org.platform.life_log.enums.AiProvider.GEMINI;
import static org.platform.life_log.enums.AiProvider.OPENAI;
import static org.platform.life_log.enums.AiProvider.OPENROUTER;
import static org.platform.life_log.service.ai.pricing.OpenRouterIdMapper.map;

import org.junit.jupiter.api.Test;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 21:00
 */
class OpenRouterIdMapperTest {

    @Test
    void mapper() {
        assertThat(map(ANTHROPIC, "claude-sonnet-4-5-20250929")).hasValue("anthropic/claude-sonnet-4.5");
        assertThat(map(OPENAI, "gpt-4o")).hasValue("openai/gpt-4o");
        assertThat(map(GEMINI, "gemini-2.5-flash")).hasValue("google/gemini-2.5-flash");
        assertThat(map(OPENROUTER, "x/y")).hasValue("x/y");
    }
}
