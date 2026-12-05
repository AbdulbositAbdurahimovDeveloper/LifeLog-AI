package org.platform.life_log.service.ai.contract;

import java.util.List;
import java.util.Set;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.ai.AiCall;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.ai.ModelInfo;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 17:00
 */
public interface AiAdapter {

    Set<AiProvider> providers();

    AiCompletion complete(AiProvider provider, AiCall call);

    List<ModelInfo> listModels(AiProvider provider);
}
