package org.platform.life_log.service.contract;

import java.util.Optional;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.payload.records.AiSettingsView;
import org.platform.life_log.payload.records.ModelSelection;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:00
 */
public interface AiSettingsService {

    Optional<ModelSelection> selectFor(AppUser user);

    void setCandidate(AiProvider provider, String model, AppUser admin);

    void startTestMode(AppUser admin);

    void stopTestMode(AppUser admin);

    void markCandidateTested(ModelSelection used);

    ModelSelection activate(AppUser admin);

    void cancelCandidate(AppUser admin);

    AiSettingsView view();
}
