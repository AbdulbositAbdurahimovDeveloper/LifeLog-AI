package org.platform.life_log.service.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.exception.AiHttpException;
import org.platform.life_log.payload.ai.AiCall;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.ai.ModelInfo;
import org.platform.life_log.service.ai.contract.AiAdapter;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:20
 */
class AiClientTest {

    private static final AiCall CALL = new AiCall("m", "s", List.of(), false);
    private static final AiCompletion OK = new AiCompletion("ok", 1, 2, null, 5);

    private final FakeAdapter adapter = new FakeAdapter();
    private final AppProp appProp = new AppProp();
    private final AiClient client = new AiClient(List.of(adapter), appProp);

    @Test
    void complete_retriesOnceOnRetryable() {
        adapter.outcomes.add(new AiHttpException(503, "http_503", true, "down"));
        adapter.outcomes.add(OK);

        assertThat(client.complete(AiProvider.OPENAI, CALL)).isEqualTo(OK);
        assertThat(adapter.calls).isEqualTo(2);
    }

    @Test
    void complete_noRetryOn4xx() {
        adapter.outcomes.add(new AiHttpException(400, "http_400", false, "bad"));
        adapter.outcomes.add(OK);

        assertThatThrownBy(() -> client.complete(AiProvider.OPENAI, CALL)).isInstanceOf(AiHttpException.class);
        assertThat(adapter.calls).isEqualTo(1);
    }

    @Test
    void availableProviders_onlyThoseWithKeys() {
        appProp.getAi().setGeminiKey("g");
        appProp.getAi().setOpenaiKey("o");
        appProp.getAi().setOpenrouterKey("r");
        appProp.getAi().setAnthropicKey(" ");

        assertThat(client.availableProviders())
                .containsExactly(AiProvider.OPENROUTER, AiProvider.OPENAI, AiProvider.GEMINI);
    }

    @Test
    void unregisteredProvider_throwsIllegalState() {
        assertThatThrownBy(() -> client.complete(AiProvider.GEMINI, CALL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("GEMINI");
    }

    private static class FakeAdapter implements AiAdapter {

        private final Deque<Object> outcomes = new ArrayDeque<>();
        private int calls;

        @Override
        public Set<AiProvider> providers() {
            return EnumSet.of(AiProvider.OPENAI);
        }

        @Override
        public AiCompletion complete(AiProvider provider, AiCall call) {
            calls++;
            Object next = outcomes.poll();
            if (next instanceof RuntimeException e) {
                throw e;
            }
            return (AiCompletion) next;
        }

        @Override
        public List<ModelInfo> listModels(AiProvider provider) {
            return List.of();
        }
    }
}
