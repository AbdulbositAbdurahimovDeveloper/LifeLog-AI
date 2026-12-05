package org.platform.life_log.service.ai;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.exception.AiHttpException;
import org.platform.life_log.payload.ai.AiCall;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.ai.ModelInfo;
import org.platform.life_log.service.ai.contract.AiAdapter;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:00
 */
@Slf4j
@Component
public class AiClient {

    // tartib muhim: admin panelda shu tartibda ko'rsatiladi
    private static final List<AiProvider> ORDER = List.of(
            AiProvider.OPENROUTER,
            AiProvider.OPENAI,
            AiProvider.ANTHROPIC,
            AiProvider.GEMINI);

    private final Map<AiProvider, AiAdapter> adapters = new EnumMap<>(AiProvider.class);
    private final AppProp appProp;

    public AiClient(List<AiAdapter> adapterList, AppProp appProp) {
        adapterList.forEach(adapter -> adapter.providers().forEach(provider -> adapters.put(provider, adapter)));
        this.appProp = appProp;
    }

    public AiCompletion complete(AiProvider provider, AiCall call) {
        AiAdapter adapter = adapterOf(provider);
        try {
            return adapter.complete(provider, call);
        } catch (AiHttpException e) {
            if (!e.retryable()) {
                throw e;
            }
            log.warn("AI call failed, retrying once. provider={}, status={}, code={}", provider, e.status(), e.code());
            return adapter.complete(provider, call);
        }
    }

    public List<ModelInfo> listModels(AiProvider provider) {
        return adapterOf(provider).listModels(provider);
    }

    public Set<AiProvider> availableProviders() {
        Set<AiProvider> result = new LinkedHashSet<>();
        for (AiProvider provider : ORDER) {
            if (!appProp.getAi().keyOf(provider).isBlank()) {
                result.add(provider);
            }
        }
        return result;
    }

    private AiAdapter adapterOf(AiProvider provider) {
        AiAdapter adapter = adapters.get(provider);
        if (adapter == null) {
            throw new IllegalStateException("No AI adapter registered for provider " + provider);
        }
        return adapter;
    }
}
