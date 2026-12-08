package org.platform.life_log.service.ai.food;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiPurpose;
import org.platform.life_log.exception.AiHttpException;
import org.platform.life_log.exception.AiNotConfiguredException;
import org.platform.life_log.exception.AiUnavailableException;
import org.platform.life_log.exception.AnalysisParseException;
import org.platform.life_log.exception.DailyLimitExceededException;
import org.platform.life_log.payload.ai.AiCall;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.ai.food.AnalysisOutcome;
import org.platform.life_log.payload.ai.food.AnalysisRequest;
import org.platform.life_log.payload.ai.food.AnalysisResult;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.payload.records.UsageRecord;
import org.platform.life_log.service.ai.AiClient;
import org.platform.life_log.service.contract.AiSettingsService;
import org.platform.life_log.service.contract.AiUsageService;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.telegram.sender.AdminNotifier;
import org.springframework.stereotype.Component;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:00
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FoodAnalyzer {

    private static final String INVALID_JSON = "invalid_json";

    private final AiClient aiClient;
    private final AiSettingsService settings;
    private final AiUsageService usage;
    private final AdminNotifier adminNotifier;
    private final DailyLimitService dailyLimit;
    private final AnalysisParser parser;
    private final PromptFactory prompts;

    public AnalysisOutcome analyze(AnalysisRequest req) {
        AppUser user = req.user();
        ModelSelection model = settings.selectFor(user).orElseThrow(AiNotConfiguredException::new);
        if (!dailyLimit.tryConsume(user)) {
            throw new DailyLimitExceededException(user.getId());
        }
        AiPurpose purpose = model.candidate() ? AiPurpose.TEST : req.purpose();
        AiCall call = prompts.analysis(model.model(), req);

        List<Long> usageIds = new ArrayList<>();
        AiCompletion first = complete(req, model, purpose, call);
        Optional<AnalysisResult> result = parseAndRecord(req, model, purpose, first, usageIds);
        if (result.isEmpty()) {
            AiCompletion second = complete(req, model, purpose, prompts.repair(call, first.text()));
            result = parseAndRecord(req, model, purpose, second, usageIds);
        }
        if (result.isEmpty()) {
            adminNotifier.notifyAiErrorThrottled(INVALID_JSON);
        }
        AnalysisResult parsed = result.orElseThrow(() -> new AiUnavailableException(
                "AI returned invalid JSON twice. userId=" + user.getId()));
        if (model.candidate()) {
            settings.markCandidateTested(model);
        }
        return new AnalysisOutcome(parsed, model, usageIds);
    }

    private AiCompletion complete(AnalysisRequest req, ModelSelection model, AiPurpose purpose, AiCall call) {
        try {
            return aiClient.complete(model.provider(), call);
        } catch (AiHttpException e) {
            log.warn("AI call failed. userId={}, provider={}, status={}, code={}",
                    req.user().getId(), model.provider(), e.status(), e.code());
            usage.record(new UsageRecord(req.user(), model, purpose, null, false, e.code(), req.mealId()));
            adminNotifier.notifyAiErrorThrottled(e.code());
            throw new AiUnavailableException("AI call failed. code=" + e.code());
        }
    }

    // har bir chaqiruv usage'ga yoziladi; yaroqsiz javobda token va narx baribir saqlanadi
    private Optional<AnalysisResult> parseAndRecord(
            AnalysisRequest req,
            ModelSelection model,
            AiPurpose purpose,
            AiCompletion completion,
            List<Long> usageIds) {
        Optional<AnalysisResult> result;
        try {
            result = Optional.of(parser.parse(completion.text()));
        } catch (AnalysisParseException e) {
            log.warn("AI response is invalid. userId={}, model={}, reason={}",
                    req.user().getId(), model.model(), e.getMessage());
            result = Optional.empty();
        }
        boolean ok = result.isPresent();
        usageIds.add(usage.record(new UsageRecord(
                req.user(), model, purpose, completion, ok, ok ? null : INVALID_JSON, req.mealId())));
        return result;
    }
}
