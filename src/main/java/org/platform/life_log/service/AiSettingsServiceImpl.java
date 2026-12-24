package org.platform.life_log.service;

import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AiSettings;
import org.platform.life_log.entity.AiSettingsChange;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AdminAction;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.Role;
import org.platform.life_log.payload.records.AiSettingsView;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.repository.AiSettingsChangeRepository;
import org.platform.life_log.repository.AiSettingsRepository;
import org.platform.life_log.repository.AppUserRepository;
import org.platform.life_log.service.contract.AdminAuditService;
import org.platform.life_log.service.contract.AiSettingsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 20:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiSettingsServiceImpl implements AiSettingsService {

    private static final long SETTINGS_ID = 1L;

    private final AiSettingsRepository settingsRepository;
    private final AiSettingsChangeRepository changeRepository;
    private final AppUserRepository userRepository;
    private final AdminAuditService audit;
    private final Clock clock;

    @Override
    @Transactional
    public Optional<ModelSelection> selectFor(AppUser user) {
        AiSettings settings = load();
        if (user.getRole() == Role.ADMIN && user.isAiTestMode() && settings.getCandidateProvider() != null) {
            return Optional.of(candidate(settings));
        }
        return Optional.ofNullable(active(settings));
    }

    @Override
    @Transactional
    public void setCandidate(AiProvider provider, String model, AppUser admin) {
        AiSettings settings = load();
        settings.setCandidateProvider(provider);
        settings.setCandidateModel(model);
        settings.setCandidateTestOk(false);
        touch(settings, admin);
        audit.record(admin, null, AdminAction.AI_CANDIDATE_SET, Map.of("to", label(provider, model)));
        log.info("AI candidate set. provider={}, model={}, adminId={}", provider, model, admin.getId());
    }

    @Override
    @Transactional
    public void startTestMode(AppUser admin) {
        if (load().getCandidateProvider() == null) {
            throw new IllegalStateException("No AI candidate to test");
        }
        setTestMode(admin, true);
    }

    @Override
    @Transactional
    public void stopTestMode(AppUser admin) {
        setTestMode(admin, false);
    }

    @Override
    @Transactional
    public void markCandidateTested(ModelSelection used) {
        AiSettings settings = load();
        if (used.candidate() && settings.getCandidateProvider() == used.provider()
                && used.model().equals(settings.getCandidateModel())) {
            settings.setCandidateTestOk(true);
        }
    }

    @Override
    @Transactional
    public ModelSelection activate(AppUser admin) {
        AiSettings settings = load();
        if (settings.getCandidateProvider() == null || !settings.isCandidateTestOk()) {
            throw new IllegalStateException("AI candidate is not tested");
        }
        AiSettingsChange change = new AiSettingsChange();
        change.setChangedBy(admin);
        change.setOldProvider(settings.getActiveProvider());
        change.setOldModel(settings.getActiveModel());
        change.setNewProvider(settings.getCandidateProvider());
        change.setNewModel(settings.getCandidateModel());
        change.setChangedAt(clock.instant());
        changeRepository.save(change);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("from", label(settings.getActiveProvider(), settings.getActiveModel()));
        details.put("to", label(settings.getCandidateProvider(), settings.getCandidateModel()));
        audit.record(admin, null, AdminAction.AI_MODEL_ACTIVATED, details);

        settings.setActiveProvider(settings.getCandidateProvider());
        settings.setActiveModel(settings.getCandidateModel());
        clearCandidate(settings, admin);
        log.info("AI model activated. provider={}, model={}, adminId={}",
                settings.getActiveProvider(), settings.getActiveModel(), admin.getId());
        return active(settings);
    }

    @Override
    @Transactional
    public void cancelCandidate(AppUser admin) {
        AiSettings settings = load();
        if (settings.getCandidateProvider() != null) {
            audit.record(admin, null, AdminAction.AI_CANDIDATE_CANCELLED,
                    Map.of("from", label(settings.getCandidateProvider(), settings.getCandidateModel())));
        }
        clearCandidate(settings, admin);
        log.info("AI candidate cancelled. adminId={}", admin.getId());
    }

    @Override
    @Transactional
    public AiSettingsView view() {
        AiSettings settings = load();
        ModelSelection candidate = settings.getCandidateProvider() == null ? null : candidate(settings);
        return new AiSettingsView(active(settings), candidate, settings.isCandidateTestOk());
    }

    private AiSettings load() {
        // TRUNCATE app_user CASCADE qatorni o'chirib yuborishi mumkin, shuning uchun yo'q bo'lsa qayta yaratiladi
        return settingsRepository.findById(SETTINGS_ID).orElseGet(() -> {
            AiSettings empty = new AiSettings();
            empty.setId(SETTINGS_ID);
            return settingsRepository.save(empty);
        });
    }

    private void touch(AiSettings settings, AppUser admin) {
        settings.setUpdatedBy(admin);
        settings.setUpdatedAt(clock.instant());
    }

    private void clearCandidate(AiSettings settings, AppUser admin) {
        settings.setCandidateProvider(null);
        settings.setCandidateModel(null);
        settings.setCandidateTestOk(false);
        touch(settings, admin);
        userRepository.clearAiTestMode();
        admin.setAiTestMode(false);
    }

    private void setTestMode(AppUser admin, boolean value) {
        userRepository.updateAiTestMode(admin.getId(), value);
        admin.setAiTestMode(value);
    }

    // Jurnal uchun; model hali tanlanmagan bo'lsa null
    private String label(AiProvider provider, String model) {
        return provider == null ? null : provider.name() + "/" + model;
    }

    private ModelSelection active(AiSettings settings) {
        return settings.getActiveProvider() == null
                ? null
                : new ModelSelection(settings.getActiveProvider(), settings.getActiveModel(), false);
    }

    private ModelSelection candidate(AiSettings settings) {
        return new ModelSelection(settings.getCandidateProvider(), settings.getCandidateModel(), true);
    }
}
