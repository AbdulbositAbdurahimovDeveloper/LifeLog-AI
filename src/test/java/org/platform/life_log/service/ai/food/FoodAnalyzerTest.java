package org.platform.life_log.service.ai.food;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.platform.life_log.entity.AppUser;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.enums.AiPurpose;
import org.platform.life_log.exception.AiHttpException;
import org.platform.life_log.exception.AiNotConfiguredException;
import org.platform.life_log.exception.AiUnavailableException;
import org.platform.life_log.exception.DailyLimitExceededException;
import org.platform.life_log.payload.ai.AiCall;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.ai.AiTurn;
import org.platform.life_log.payload.ai.AiTurn.Speaker;
import org.platform.life_log.payload.ai.food.AnalysisContext;
import org.platform.life_log.payload.ai.food.AnalysisOutcome;
import org.platform.life_log.payload.ai.food.AnalysisRequest;
import org.platform.life_log.payload.records.ModelSelection;
import org.platform.life_log.payload.records.UsageRecord;
import org.platform.life_log.service.ai.AiClient;
import org.platform.life_log.service.contract.AiSettingsService;
import org.platform.life_log.service.contract.AiUsageService;
import org.platform.life_log.service.contract.DailyLimitService;
import org.platform.life_log.service.telegram.sender.AdminNotifier;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 22:50
 */
class FoodAnalyzerTest {

    private static final ModelSelection ACTIVE = new ModelSelection(AiProvider.OPENAI, "gpt-4o", false);
    private static final ModelSelection CANDIDATE = new ModelSelection(AiProvider.GEMINI, "gemini-x", true);
    private static final String VALID = """
            {"is_food":true,"kind":"DISH","items":[{"name":"Palov","canonical_name":"plov","grams":300,
             "grams_source":"ESTIMATED","per_100g":{"kcal":160,"protein":5,"fat":7,"carbs":20},
             "identification_confidence":85,"portion_confidence":45}],"questions":[],"note":null}""";

    private final AiClient client = mock(AiClient.class);
    private final AiSettingsService settings = mock(AiSettingsService.class);
    private final AiUsageService usage = mock(AiUsageService.class);
    private final AdminNotifier notifier = mock(AdminNotifier.class);
    private final DailyLimitService limits = mock(DailyLimitService.class);
    private final PromptFactory prompts = new PromptFactory();
    private final FoodAnalyzer analyzer = new FoodAnalyzer(
            client, settings, usage, notifier, limits, new AnalysisParser(JsonMapper.builder().build()), prompts);

    private final AppUser user = new AppUser();
    private final AnalysisRequest request = new AnalysisRequest(user, List.of(), "palov", null, AiPurpose.ANALYZE, 7L);

    @BeforeEach
    void setUp() {
        when(settings.selectFor(user)).thenReturn(Optional.of(ACTIVE));
    }

    private static AiCompletion completion(String text) {
        return new AiCompletion(text, 100, 50, null, 200);
    }

    private List<UsageRecord> usageRecords() {
        ArgumentCaptor<UsageRecord> captor = ArgumentCaptor.forClass(UsageRecord.class);
        verify(usage, atLeastOnce()).record(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void noActiveModel_throwsNotConfigured_noAiCall() {
        when(settings.selectFor(user)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analyzer.analyze(request)).isInstanceOf(AiNotConfiguredException.class);
        verify(client, never()).complete(any(), any());
        verify(limits, never()).requireBudget(any());
    }

    @Test
    void limitExceeded_throws_noAiCall() {
        doThrow(new DailyLimitExceededException(1L, DailyLimitExceededException.Reason.USER))
                .when(limits).requireBudget(user);

        assertThatThrownBy(() -> analyzer.analyze(request)).isInstanceOf(DailyLimitExceededException.class);
        verify(client, never()).complete(any(), any());
    }

    @Test
    void invalidThenValidJson_secondCallHasFixTurns_twoUsageRecords() {
        when(client.complete(eq(AiProvider.OPENAI), any())).thenReturn(completion("bu json emas"), completion(VALID));

        AnalysisOutcome outcome = analyzer.analyze(request);

        assertThat(outcome.result().items()).hasSize(1);
        assertThat(outcome.model()).isEqualTo(ACTIVE);
        ArgumentCaptor<AiCall> calls = ArgumentCaptor.forClass(AiCall.class);
        verify(client, times(2)).complete(eq(AiProvider.OPENAI), calls.capture());
        assertThat(calls.getAllValues().get(0).jsonOutput()).isTrue();
        List<AiTurn> turns = calls.getAllValues().get(1).turns();
        assertThat(turns.get(turns.size() - 2)).extracting(AiTurn::speaker, AiTurn::text)
                .containsExactly(Speaker.ASSISTANT, "bu json emas");
        assertThat(turns.get(turns.size() - 1).speaker()).isEqualTo(Speaker.USER);
        assertThat(turns.get(turns.size() - 1).text()).isEqualTo(prompts.fixJsonPrompt());
        List<UsageRecord> records = usageRecords();
        assertThat(records.get(0).completion()).isNotNull();
        assertThat(records).extracting(UsageRecord::success, UsageRecord::errorCode, UsageRecord::mealId)
                .containsExactly(
                        tuple(false, "invalid_json", 7L),
                        tuple(true, null, 7L));
        verify(limits, times(1)).requireBudget(user);
    }

    @Test
    void twoInvalidJson_throwsUnavailable() {
        when(client.complete(any(), any())).thenReturn(completion("xato"), completion("yana xato"));

        assertThatThrownBy(() -> analyzer.analyze(request)).isInstanceOf(AiUnavailableException.class);
        assertThat(usageRecords()).extracting(UsageRecord::errorCode).containsExactly("invalid_json", "invalid_json");
    }

    @Test
    void httpError_notifiesAdmins_throwsUnavailable() {
        when(client.complete(any(), any())).thenThrow(new AiHttpException(500, "server_error", true, "boom"));

        assertThatThrownBy(() -> analyzer.analyze(request)).isInstanceOf(AiUnavailableException.class);
        verify(notifier).notifyAiErrorThrottled("server_error");
        UsageRecord record = usageRecords().get(0);
        assertThat(record.success()).isFalse();
        assertThat(record.completion()).isNull();
        assertThat(record.errorCode()).isEqualTo("server_error");
    }

    @Test
    void candidateModel_marksTested_purposeTest() {
        when(settings.selectFor(user)).thenReturn(Optional.of(CANDIDATE));
        when(client.complete(eq(AiProvider.GEMINI), any())).thenReturn(completion(VALID));
        AnalysisContext context = new AnalysisContext(VALID, "300 gramm");

        analyzer.analyze(new AnalysisRequest(user, null, null, context, AiPurpose.CLARIFY, null));

        verify(settings).markCandidateTested(CANDIDATE);
        assertThat(usageRecords()).singleElement().satisfies(r -> {
            assertThat(r.purpose()).isEqualTo(AiPurpose.TEST);
            assertThat(r.success()).isTrue();
        });
        ArgumentCaptor<AiCall> call = ArgumentCaptor.forClass(AiCall.class);
        verify(client).complete(eq(AiProvider.GEMINI), call.capture());
        assertThat(call.getValue().turns()).extracting(AiTurn::speaker, AiTurn::text)
                .containsExactly(
                        tuple(Speaker.USER, ""),
                        tuple(Speaker.ASSISTANT, VALID),
                        tuple(Speaker.USER, "300 gramm"));
    }
}
