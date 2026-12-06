package org.platform.life_log.service.ai.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.enums.AiProvider;
import org.platform.life_log.exception.AiHttpException;
import org.platform.life_log.payload.ai.AiCall;
import org.platform.life_log.payload.ai.AiCompletion;
import org.platform.life_log.payload.ai.AiTurn;
import org.platform.life_log.payload.ai.ImageInput;
import org.platform.life_log.payload.ai.ModelInfo;
import org.platform.life_log.support.MockServerSupport;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 19:05
 */
class GeminiAdapterTest {

    private static final String KEY = "gemini-test-secret-key";
    private static final String OK_BODY = """
            {"candidates":[{"content":{"parts":[{"text":"salom"}]}}],
             "usageMetadata":{"promptTokenCount":11,"candidatesTokenCount":7}}""";

    private MockServerSupport server;
    private GeminiAdapter adapter;

    @BeforeEach
    void setUp() {
        server = new MockServerSupport();
        var appProp = new AppProp();
        appProp.getAi().setGeminiKey(KEY);
        appProp.getAi().getBaseUrls().put("gemini", server.url());
        adapter = new GeminiAdapter(appProp, WebClient.builder(), JsonMapper.builder().build());
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void complete_sendsKeyHeader_inlineData_jsonMimeType() {
        server.enqueueJson(200, OK_BODY);
        var image = new ImageInput(new byte[] {1, 2, 3}, "image/jpeg");
        var turn = new AiTurn(AiTurn.Speaker.USER, "bu nima?", List.of(image));

        adapter.complete(AiProvider.GEMINI, new AiCall("gemini-x", "sen yordamchisan", List.of(turn), true));

        JsonNode body = server.takeJson();
        assertThat(server.lastPath()).isEqualTo("/models/gemini-x:generateContent");
        assertThat(server.lastQuery()).isNull();
        assertThat(server.lastHeader("x-goog-api-key")).isEqualTo(KEY);
        assertThat(body.get("systemInstruction").get("parts").get(0).get("text").asText())
                .isEqualTo("sen yordamchisan");
        assertThat(body.get("generationConfig").get("responseMimeType").asText()).isEqualTo("application/json");
        JsonNode content = body.get("contents").get(0);
        assertThat(content.get("role").asText()).isEqualTo("user");
        JsonNode inline = content.get("parts").get(0).get("inline_data");
        assertThat(inline.get("mime_type").asText()).isEqualTo("image/jpeg");
        assertThat(inline.get("data").asText()).isEqualTo("AQID");
        assertThat(content.get("parts").get(1).get("text").asText()).isEqualTo("bu nima?");
    }

    @Test
    void imageOnlyTurn_sendsNoEmptyTextPart() {
        server.enqueueJson(200, OK_BODY);
        var image = new ImageInput(new byte[] {1, 2, 3}, "image/png");
        var turns = List.of(
                new AiTurn(AiTurn.Speaker.USER, "", List.of(image)),
                new AiTurn(AiTurn.Speaker.USER, null, List.of(image)));

        adapter.complete(AiProvider.GEMINI, new AiCall("gemini-x", " ", turns, false));

        JsonNode body = server.takeJson();
        assertThat(body.has("systemInstruction")).isFalse();
        assertThat(body.has("generationConfig")).isFalse();
        for (int i = 0; i < 2; i++) {
            JsonNode parts = body.get("contents").get(i).get("parts");
            assertThat(parts).hasSize(1);
            assertThat(parts.get(0).has("inline_data")).isTrue();
        }
    }

    @Test
    void assistantTurn_hasRoleModel() {
        server.enqueueJson(200, OK_BODY);
        var turns = List.of(textTurn("savol"), new AiTurn(AiTurn.Speaker.ASSISTANT, "javob", List.of()));

        adapter.complete(AiProvider.GEMINI, new AiCall("gemini-x", "s", turns, false));

        assertThat(server.takeJson().get("contents").get(1).get("role").asText()).isEqualTo("model");
    }

    @Test
    void complete_readsUsageMetadata() {
        server.enqueueJson(200, """
                {"candidates":[{"content":{"parts":[{"text":"bir "},{"text":"ikki"}]}}],
                 "usageMetadata":{"promptTokenCount":11,"candidatesTokenCount":7}}""");

        AiCompletion result = adapter.complete(AiProvider.GEMINI,
                new AiCall("gemini-x", "s", List.of(textTurn("hi")), false));

        assertThat(result.text()).isEqualTo("bir ikki");
        assertThat(result.inputTokens()).isEqualTo(11);
        assertThat(result.outputTokens()).isEqualTo(7);
        assertThat(result.reportedCostUsd()).isNull();
    }

    @Test
    void listModels_stripsPrefix_keepsGenerateContentOnly() {
        server.enqueueJson(200, """
                {"models":[
                  {"name":"models/gemini-x","displayName":"Gemini X",
                   "supportedGenerationMethods":["generateContent","countTokens"]},
                  {"name":"models/gemini-y",
                   "supportedGenerationMethods":["generateContent"]},
                  {"name":"models/embed-z","displayName":"Embed Z",
                   "supportedGenerationMethods":["embedContent"]}]}""");

        List<ModelInfo> models = adapter.listModels(AiProvider.GEMINI);

        server.takeJson();
        assertThat(server.lastPath()).isEqualTo("/models");
        assertThat(server.lastQuery()).isEqualTo("pageSize=1000");
        assertThat(server.lastHeader("x-goog-api-key")).isEqualTo(KEY);
        assertThat(models).hasSize(2);
        assertThat(models.get(0).id()).isEqualTo("gemini-x");
        assertThat(models.get(0).name()).isEqualTo("Gemini X");
        assertThat(models.get(0).supportsImages()).isNull();
        assertThat(models.get(0).inputPricePerM()).isNull();
        assertThat(models.get(0).outputPricePerM()).isNull();
        assertThat(models.get(1).id()).isEqualTo("gemini-y");
        assertThat(models.get(1).name()).isEqualTo("gemini-y");
    }

    @Test
    void blockedPrompt_mapsToNonRetryableBadResponse() {
        server.enqueueJson(200, "{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}");
        var call = new AiCall("gemini-x", "s", List.of(textTurn("hi")), false);

        assertThatThrownBy(() -> adapter.complete(AiProvider.GEMINI, call))
                .isInstanceOfSatisfying(AiHttpException.class, e -> {
                    assertThat(e.code()).isEqualTo("bad_response");
                    assertThat(e.retryable()).isFalse();
                });
    }

    @Test
    void status503_isRetryable_withoutKeyLeak() {
        server.enqueueJson(503, "{\"error\":{\"code\":503,\"message\":\"" + KEY + "\"}}");
        var call = new AiCall("gemini-x", "s", List.of(textTurn("hi")), false);

        assertThatThrownBy(() -> adapter.complete(AiProvider.GEMINI, call))
                .isInstanceOfSatisfying(AiHttpException.class, e -> {
                    assertThat(e.status()).isEqualTo(503);
                    assertThat(e.retryable()).isTrue();
                    assertThat(e.getMessage()).doesNotContain(KEY);
                    assertThat(e.toString()).doesNotContain(KEY);
                });
    }

    private static AiTurn textTurn(String text) {
        return new AiTurn(AiTurn.Speaker.USER, text, List.of());
    }
}
